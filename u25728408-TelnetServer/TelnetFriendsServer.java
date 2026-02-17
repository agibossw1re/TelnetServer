import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class TelnetFriendsServer {
    private static final int PORT = 5555;
    private static final String DATA_FILE = "friends_db.txt";
    private static final Map<String, String> friendsList = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        loadDatabase();
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Telnet Friends Server started on port " + PORT);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new ClientHandler(clientSocket).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static synchronized void loadDatabase() {
        try (BufferedReader reader = new BufferedReader(new FileReader(DATA_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",", 2);
                if (parts.length == 2) {
                    friendsList.put(parts[0], parts[1]);
                }
            }
        } catch (IOException e) {
            System.out.println("Database file not found. Creating a new one...");
        }
    }

    private static synchronized void saveDatabase() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(DATA_FILE))) {
            for (var entry : friendsList.entrySet()) {
                writer.write(entry.getKey() + "," + entry.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static class ClientHandler extends Thread {
        private final Socket socket;
        private PrintWriter out;
        private BufferedReader in;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);
                out.println("\033[2J\033[HWelcome to the Telnet Friends Server!\n");
                handleClient();
            } catch (IOException e) {
                e.printStackTrace();
            } finally {
                try {
                    socket.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        private void handleClient() throws IOException {
            String command;
            while (true) {
                out.println("\n1. Add Friend\n2. Search Friend\n3. Delete Friend\n4. List Friends\n5. Exit\nEnter choice: ");
                command = in.readLine();
                if (command == null || command.equals("5")) break;
                processCommand(command);
            }
        }

        private void processCommand(String command) throws IOException {
            switch (command) {
                case "1":
                    out.print("Enter Friend's Name: ");
                    out.flush();
                    String name = in.readLine();
                    out.print("Enter Phone Number: ");
                    out.flush();
                    String number = in.readLine();
                    if (name != null && number != null) {
                        friendsList.put(name, number);
                        saveDatabase();
                        out.println("Friend added successfully!");
                    }
                    break;
                case "2":
                    out.print("Enter Friend's Name to Search: ");
                    out.flush();
                    String searchName = in.readLine();
                    out.println(friendsList.getOrDefault(searchName, "Not found."));
                    break;
                case "3":
                    out.print("Enter Friend's Name to Delete: ");
                    out.flush();
                    String deleteName = in.readLine();
                    if (friendsList.remove(deleteName) != null) {
                        saveDatabase();
                        out.println("Friend deleted successfully!");
                    } else {
                        out.println("Friend not found.");
                    }
                    break;
                case "4":
                    out.println("\nFriends List:");
                    friendsList.forEach((key, value) -> out.println(key + " - " + value));
                    break;
                default:
                    out.println("Invalid choice. Try again.");
            }
        }
    }
}

