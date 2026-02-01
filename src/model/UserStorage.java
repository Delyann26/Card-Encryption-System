package model;

import java.util.HashMap;
import java.util.Map;

public class UserStorage {

    private Map<String, User> users;

    public UserStorage() {
        users = new HashMap<>();
    }

    public Map<String, User> getUsers() {
        return users;
    }

    //used for the XML deserialization
    public void setUsers(Map<String, User> users) {
        this.users = (users == null) ? new HashMap<>() : new HashMap<>(users);
    }

    public void addUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }
        if (users.putIfAbsent(user.getUsername(), user) != null) {
            throw new IllegalArgumentException("User already exists");
        }
    }

    public void removeUser(String username) {
        if(username == null) {
            throw new IllegalArgumentException("Username cannot be null");
        }
        if(users.remove(username) == null) {
            throw new IllegalArgumentException("User does not exist");
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, User> entry : users.entrySet()) {
            sb.append(entry.getValue().toString()).append("\n");
        }
        return sb.toString();
    }

}
