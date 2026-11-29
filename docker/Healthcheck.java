import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Проверка готовности приложения для запуска зависимых контейнеров compose. */
public class Healthcheck {
  /** Получаем состояние приложения по HTTP и возвращаем код завершения для Docker. */
  public static void main(String[] args) throws Exception {
    try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build()) {
      var request =
          HttpRequest.newBuilder(URI.create(args[0])).timeout(Duration.ofSeconds(3)).GET().build();
      var response = client.send(request, HttpResponse.BodyHandlers.discarding());
      System.exit(response.statusCode() == 200 ? 0 : 1);
    }
  }
}
