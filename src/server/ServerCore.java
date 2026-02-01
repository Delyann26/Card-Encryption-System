package server;

import model.Rights;
import model.User;
import model.UserStorage;
import xml.XMLUtil;
import crypto.EncryptionService;
import javafx.concurrent.Task;

import javax.naming.AuthenticationException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static xml.XMLUtil.serializeToXML;

public class ServerCore {
    private final EncryptionService encryptionService;
    private  UserStorage userStorage;

    private ServerSocket serverSocket;
    private int activeClients;

    private Consumer<Integer> onActiveClientsChanged = (n) -> {};
    private Consumer<String> onLog = (s) -> {};

    public ServerCore() throws IOException {
        this.encryptionService = new EncryptionService(5);
        try {
            this.userStorage = XMLUtil.deserializeFromXML("users.xml");
        } catch (Exception e) {
            userStorage = new UserStorage();
        }
    }

    public UserStorage getUserStorage() {
        return userStorage;
    }

    public void setOnActiveClientsChanged(Consumer<Integer> cb) {
        this.onActiveClientsChanged = cb;
    }

    public void setOnLog(Consumer<String> cb) {
        this.onLog = cb;
    }

    public Task<Void> createStartServerTask(int port) {
        return new Task<>() {
            @Override
            protected Void call() {
                try {
                    serverSocket = new ServerSocket(port);
                    onLog.accept("Server started on port " + port);

                    while (true) {
                        Socket client;
                        try {
                            client = serverSocket.accept();
                        } catch (IOException e) {
                            break;
                        }

                        Thread t = new Thread(() -> {
                            try {
                                handleClient(client);
                            } finally {
                                try {
                                    client.close();
                                } catch (IOException ignored) {
                                }
                                onLog.accept("Client disconnected: " + client.getRemoteSocketAddress());
                            }
                        });
                        t.setDaemon(true);
                        t.start();
                    }

                } catch (IOException e) {
                    onLog.accept("Server error: " + e.getMessage());
                } finally {
                    onLog.accept("Server stopped.");
                }
                return null;
            }
        };
    }

    public void stopServer() {
        try {
            if (serverSocket != null) {
                serverSocket.close(); //cancels .accept
            }
        } catch (IOException ignored) {}
    }

    private synchronized void incrementActiveClients() {
        activeClients++;
        onActiveClientsChanged.accept(activeClients);
    }

    private synchronized void decrementActiveClients() {
        activeClients--;
        if (activeClients < 0) {
            activeClients = 0;
        }
        onActiveClientsChanged.accept(activeClients);
    }

    private void handleClient(Socket socket) {
        User sessionUser = null;
        try (
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true)
        ) {
            out.println("OK CONNECT");

            String line;
            while ((line = in.readLine()) != null) {
                String[] tokens = line.split("\\s+");
                String command = tokens[0];
                try {
                    switch (command) {
                        case "LOGIN" -> {
                            String username = tokens[1];
                            String password = tokens[2];
                            sessionUser = authenticate(username, password);
                            incrementActiveClients();
                            out.println("OK LOGIN");
                            onLog.accept(username + " logged in");
                        }
                        case "ENCRYPT" -> {
                            if (sessionUser == null) {
                                throw new AuthenticationException("Please LOGIN first.");
                            }
                            if (!sessionUser.getRights().contains(Rights.CAN_ENCRYPT)) {
                                throw new AuthenticationException("You are not allowed to encrypt!");
                            }
                            String cardNumber = tokens[1];
                            String cryptogram = encryptionService.encrypt(cardNumber);
                            out.println("OK ENCRYPT " + cryptogram);
                        }
                        case "DECRYPT" -> {
                            if (sessionUser == null) {
                                throw new AuthenticationException("Please LOGIN first.");
                            }
                            if (!sessionUser.getRights().contains(Rights.CAN_DECRYPT))
                                throw new AuthenticationException("You are not allowed to decrypt!");
                            String cryptogram = tokens[1];
                            String cardNumber = encryptionService.decrypt(cryptogram);
                            out.println("OK DECRYPT " + cardNumber);
                        }
                    }
                } catch (Exception e) {
                    out.println("ERR " + e.getMessage());
                }
            }

        } catch (IOException e) {
            if(sessionUser != null) {
                onLog.accept("Client " + sessionUser.getUsername() + " disconnected.");
            }
        } finally {
            if (sessionUser != null) {
                decrementActiveClients();
            }
        }
    }

    public void registerUser(String username, String password, List<Rights> rights) {
        User u = new User(username, password, rights);
        userStorage.addUser(u);
    }

    public void removeUser(String username) {
        userStorage.removeUser(username);
    }

    private User authenticate(String username, String password) throws AuthenticationException {
        User user = userStorage.getUsers().get(username);

        if (user == null) {
            throw new AuthenticationException("User not found!");
        }

        if (!user.getPassword().equals(password)) {
            throw new AuthenticationException("Wrong password!");
        }
        return user;
    }

    public void exportSortedByCryptogram() throws IOException {
        Map<String, String> cardsByCryptogram = encryptionService.getCardsByCryptogram();
        if (cardsByCryptogram.isEmpty()) {
            throw new IOException("No cards were encrypted!");
        }
        List<Map.Entry<String, String>> sortedEntries = cardsByCryptogram.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList();

        try (PrintWriter ofs = new PrintWriter(new BufferedWriter(new FileWriter("sorted_by_cryptograms.txt")), true)) {
            ofs.printf("%-17s | %-17s\n", "Cryptograms", "Card Numbers");
            for (Map.Entry<String, String> entry : sortedEntries) {
                ofs.printf("%-17s | %-17s\n", entry.getKey(), entry.getValue());
            }
        }
    }

    public void exportSortedByCardNumbers() throws IOException {
        Map<String, List<String>> cryptogramsByCard = encryptionService.getCryptogramsByCard();
        if (cryptogramsByCard.isEmpty()) {
            throw new IOException("No cards were encrypted!");
        }
        Path path = Path.of("sorted_by_card_numbers.txt");

        List<List<String>> groupedLines =
                cryptogramsByCard.entrySet().stream()
                        .sorted(Map.Entry.comparingByKey())
                        .map(e ->
                                e.getValue().stream()
                                        .map(c -> String.format("%-17s | %-17s", e.getKey(), c))
                                        .toList()
                        )
                        .toList();

        List<String> lines = new ArrayList<>();
        lines.add(String.format("%-17s | %-17s", "Card Numbers", "Cryptograms"));

        for (List<String> group : groupedLines) {
            lines.addAll(group);
        }

        Files.write(path, lines);
    }

    public void saveUsers() throws IOException {
        Path target = Path.of("users.xml");
        Path temp = Path.of("users.xml.tmp");

        serializeToXML(userStorage, temp.toString());
        Files.move(temp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        onLog.accept("Users saved to users.xml");
    }

}