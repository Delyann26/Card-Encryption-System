package model;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class User {

    private String username;
    private String password;
    private List<Rights> rights;

    public User() {
        this("default", "default", new ArrayList<>(List.of(Rights.CANNOT_ENCRYPT, Rights.CANNOT_DECRYPT)));
    }

    public User(String username, String password, List<Rights> rights) {
        setUsername(username);
        setPassword(password);
        setRights(rights);
    }

    public String getUsername() {
        return this.username;
    }

    //used for the XML deserialization
    public void setUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username cannot be null or blank!");
        }
        this.username = username;
    }

    public String getPassword() {
        return this.password;
    }

    //used for the XML deserialization
    public void setPassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password cannot be null or blank!");
        }
        this.password = password;
    }

    public List<Rights> getRights() {
        return new ArrayList<>(rights);
    }

    //used for the XML deserialization
    public void setRights(List<Rights> rights) {
        if (rights == null) {
            throw new IllegalArgumentException("Rights cannot be null!");
        }
        if(rights.size() != 2){
            throw new IllegalArgumentException("Wrong number of rights!");
        }
        this.rights = new ArrayList<>(rights);
    }

    @Override
    public String toString() {
        return String.format("User[username = %s, password = %s, rights = %s | %s]", username, password, rights.get(0).toString(), rights.get(1).toString());
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof User user)) return false;
        return Objects.equals(username, user.username) && Objects.equals(password, user.password) && Objects.equals(rights, user.rights);
    }

    @Override
    public int hashCode() {
        return Objects.hash(username, password, rights);
    }
}
