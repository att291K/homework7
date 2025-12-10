
import com.fasterxml.jackson.databind.ObjectMapper;
import jdbc.Person;
import org.h2.jdbcx.JdbcDataSource;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.Connection;
import java.sql.SQLException;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

import static jdbc.Jdbc.*;
import static jdbc.synchronizeJdbc.*;

public class Main {
    public static void main(String[] args) {

        JdbcDataSource ds = new JdbcDataSource();
        ds.setUrl("jdbc:h2:./test");
        ds.setUser("sa");
        ds.setPassword("sa");

        try (Connection connection = ds.getConnection()) {

            Runnable task = () -> {
                try {
                    syncCreateTable(connection);
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
            };
            Thread newThread = new Thread(task, "jdbc");
            newThread.start();


            int port = 8080; // Порт, который будет прослушивать сервер

            try (ServerSocket serverSocket = new ServerSocket(port)) {

                System.out.println("Сервер запущен на порту " + port);

                while (true) {
                    Socket clientSocket = serverSocket.accept(); // Ожидание входящего соединения
                    System.out.println("Новое подключение от " + clientSocket.getInetAddress().getHostAddress());

                    // Обработка запроса и отправка ответа
                    handleRequest(clientSocket, connection);
                }
            }
            catch(IOException e)
            {
                e.printStackTrace();
            }


        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

    }

    private static void handleRequest(Socket clientSocket, Connection connection) {
        try (
                BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                OutputStream outStream = clientSocket.getOutputStream();
                PrintWriter out = new PrintWriter(outStream, true);

        ) {
            // Чтение HTTP-запроса
            String requestLine = in.readLine();
            System.out.println("Запрос: " + requestLine);
            String[] request = requestLine.split(" ");

            String curFile = "";
            String contentType = "";
            String bodyResponse = "";

            if (Objects.equals(request[0], "GET")) {
                if (request[1].contains("style.css")) {
                    curFile = "./src/main/html/style.css";
                    contentType = "Content-Type: text/css";
                } else if (request[1].contains("script.js")) {
                    curFile = "./src/main/html/script.js";
                    contentType = "Content-Type: application/javascript; charset=utf-8";
                } else if (request[1].contains("3b65276a99587ce4d46f149c0eaa7256d7d1b23c")) {
                    curFile = "./src/main/html/3b65276a99587ce4d46f149c0eaa7256d7d1b23c.jpg";
                    contentType = "Content-Type: image/jpeg";
                } else if (request[1].contains("list")) {

                    List<Person> listPerson;
                    Callable<List<Person>> task = () -> {
                        try {
                            return syncReadFromTable(connection, 0);
                        } catch (SQLException e) {
                            throw new RuntimeException(e);
                        }
                    };

                    var futureTask = new FutureTask<List<Person>>(task);
                    var newThread = new Thread(futureTask);
                    newThread.start();

                    listPerson = futureTask.get();

                    StringBuilder list = new StringBuilder();
                    for (Person curPerson : listPerson){
                        list.append(curPerson.toString()).append("\n");
                    }
                    bodyResponse = String.valueOf(list);
                    contentType = "Content-Type: text/plan";


                }
                else {
                    curFile = "./src/main/html/index.html";
                    contentType = "Content-Type: text/html";
                }

                if (!curFile.isEmpty()) {
                    if (curFile.endsWith(".jpg")){

                        File imageFile = new File(curFile);
                        if (imageFile.exists()) {
                            // 1. Отправка заголовков ответа
                            String httpResponse = "HTTP/1.1 200 OK\r\n";
                            httpResponse += "Content-Type: image/jpeg\r\n"; // Измените на ваш тип изображения (png, gif и т.д.)
                            httpResponse += "Content-Length: " + imageFile.length() + "\r\n";
                            httpResponse += "Connection: close\r\n"; // Закрыть соединение после передачи
                            httpResponse += "\r\n";
                            outStream.write(httpResponse.getBytes());

                            // 2. Отправка тела ответа (бинарные данные изображения)
                            try (InputStream inStream = new FileInputStream(imageFile)) {
                                byte[] buffer = new byte[1024];
                                int bytesRead;
                                while ((bytesRead = inStream.read(buffer)) != -1) {
                                    outStream.write(buffer, 0, bytesRead);
                                }
                            }
                        } else {
                            // Отправка ошибки 404, если изображение не найдено
                            String notFoundResponse = "HTTP/1.1 404 Not Found\r\n\r\n";
                            outStream.write(notFoundResponse.getBytes());
                        }
                    }
                    else{
                        try (FileReader fr = new FileReader(curFile)) {
                            bodyResponse = fr.readAllAsString();
                        }
                        String headResponse = "HTTP/1.1 200 OK\r\n" +
                                contentType + "\r\n\r\n";// +
                        //"Content-Length: " + bodyResponse.length() + "\r\n" +
                        //"Connection: close\r\n\r\n";
                        String result = headResponse + bodyResponse;
                        out.write(result);
                    }
                }
                else{
                    String headResponse = "HTTP/1.1 200 OK\r\n" +
                            contentType + "\r\n\r\n";// +
                    //"Content-Length: " + bodyResponse.length() + "\r\n" +
                    //"Connection: close\r\n\r\n";
                    String result = headResponse + bodyResponse;
                    out.write(result);
                }
            }

            if (Objects.equals(request[0], "POST")) {

                String line;
                int contentLength = 0;
                while ((line = in.readLine()) != null && !line.isEmpty()) {
                    if (line.toLowerCase().startsWith("content-length:")) {
                        contentLength = Integer.parseInt(line.substring("content-length:".length()).trim());
                    }
                }
                // Чтение тела запроса
                if (contentLength > 0) {
                    char[] body = new char[contentLength];
                    in.read(body, 0, contentLength);
                    bodyResponse = new String(body);
                    System.out.println("Тело запроса:\n" + bodyResponse);
                }

                // обработка полученных данных
                var mapper = new ObjectMapper();
                Person person = mapper.readValue(bodyResponse, Person.class);

                Runnable task = () -> {
                    try {
                        if (request[1].contains("add")){
                            syncInsertToTable(connection, person);
                        }
                        else if (request[1].contains("del")){
                            syncDeleteFromTable(connection, person);
                        }
                        if (request[1].contains("update")){
                            syncUpdateRecordInTable(connection, person, person);
                        }
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                };
                Thread newThread = new Thread(task, "jdbc");
                newThread.start();

            }

        }

        catch (IOException e) {
            e.printStackTrace();
        } catch (ExecutionException | InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

}
