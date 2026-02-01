package client;

import javax.naming.AuthenticationException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;

public class ClientCore {

    private Socket clientSocket;
    private PrintWriter out;
    private BufferedReader in;

    public void connect(String host, int port) throws IOException {
        try {
            clientSocket = new Socket(host, port);
            out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(clientSocket.getOutputStream())), true);
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
        } catch (IOException e) {
            throw new IOException("Could not connect to server");
        }

        readResponseOrServerStopped();
    }

    public void login(String username, String password) throws IOException, AuthenticationException {
        out.println("LOGIN " + username + " " + password);
        String response = readResponseOrServerStopped();
        if (response.startsWith("ERR ")) {
            throw new AuthenticationException(response.substring(4));
        }
    }

    public String encrypt(String cardNumber) throws IOException, AuthenticationException {
        out.println("ENCRYPT " + cardNumber);
        String response = readResponseOrServerStopped();
        if (response.startsWith("ERR ")) {
            throw new AuthenticationException(response.substring(4));
        }
        return response.substring("OK ENCRYPT ".length());
    }

    public String decrypt(String cryptogram) throws IOException, AuthenticationException {
        out.println("DECRYPT " + cryptogram);
        String response = readResponseOrServerStopped();
        if (response.startsWith("ERR ")) {
            throw new AuthenticationException(response.substring(4));
        }
        return response.substring("OK DECRYPT ".length());
    }


    public void stopClient() throws IOException {
        if (out != null) {
            out.close();
        }
        if (in != null) {
            in.close();
        }
        if (clientSocket != null) {
            clientSocket.close();
        }
    }

    private String readResponseOrServerStopped() throws IOException {
        try {
            String line = in.readLine();
            if (line == null) {
                throw new IOException("Server stopped");
            }
            return line;
        } catch (IOException e) {
            throw new IOException("Server stopped");
        }
    }
}
