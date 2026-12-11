package network;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CopyOnWriteArrayList;

public class Server {

    private static CopyOnWriteArrayList<ClientHandler> clients =
            new CopyOnWriteArrayList<>();

    private static volatile String latestState;

    public Server(String addr, int port) {

        try {
            InetAddress bindAddress = InetAddress.getByName(addr);

            ServerSocket ss = new ServerSocket(port, 50, bindAddress);

            System.out.println("Server Started " + addr + ":" + port);
            System.out.println("Waiting for clients");

            int nextClientId = 1;

            /*
            for(int i = 0; i < 2; i++) {
                try{
                    ProcessBuilder pb = new ProcessBuilder(
                            "java",
                            "-cp",
                            System.getProperty("java.class.path"),
                            "Client");

                    pb.redirectErrorStream(true);
                    pb.inheritIO();

                    Process clientProcess = pb.start();

                } catch (IOException e) {
                    System.out.println(
                            "Error starting client process: "
                                    + e.getMessage());
                }
            }
            */

            while (true) {

                Socket s = ss.accept();

                System.out.println(
                        "New Client accepted: "
                                + s.getRemoteSocketAddress());

                if (nextClientId > 2) {
                    System.out.println(
                            "Both player slots are already assigned.");

                    s.close();
                    continue;
                }

                ClientHandler client =
                        new ClientHandler(s, nextClientId);

                nextClientId++;

                new Thread(client).start();
            }

        } catch (IOException e) {
            System.out.println(e);
        }
    }

    public static void broadcast(String message) {
        for (ClientHandler client : clients) {
            try {
                client.send(message);

            } catch (IOException e) {
                System.out.println(
                        "Could not send message to a client");
            }
        }
    }

    // Handles each connected client separately.
    static class ClientHandler implements Runnable {

        private final int playerNumber;

        private Socket s;
        private DataInputStream in;
        private DataOutputStream out;

        public ClientHandler(Socket socket, int playerNumber) {
            this.s = socket;
            this.playerNumber = playerNumber;
        }

        public void run() {

            try {
                in = new DataInputStream(
                        new BufferedInputStream(s.getInputStream()));

                out = new DataOutputStream(s.getOutputStream());

                clients.add(this);

                send("PLAYER|" + playerNumber);

                // A reconnecting second player receives the latest complete game state.
                if (latestState != null) {
                    send(latestState);
                }

                while (true) {

                    String m = in.readUTF();

                    System.out.println("Received: " + m);

                    if (m.equals("Over")) {
                        break;
                    }

                    if (m.startsWith("STATE|")) {
                        latestState = m;
                        broadcast(m);
                    }
                }

            } catch (IOException e) {
                System.out.println("Client disconnected");

            } finally {

                clients.remove(this);

                try {
                    if (in != null) {
                        in.close();
                    }

                    if (out != null) {
                        out.close();
                    }

                    if (s != null) {
                        s.close();
                    }

                } catch (IOException e) {
                    System.out.println(e);
                }
            }
        }

        public synchronized void send(String message)
                throws IOException {

            out.writeUTF(message);
            out.flush();
        }
    }

    public static void main(String[] args) {
        Server s = new Server("127.0.0.1", 5000);
    }
}