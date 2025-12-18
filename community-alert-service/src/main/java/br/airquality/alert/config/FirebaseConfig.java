package br.airquality.alert.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value; // Importação necessária
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream; // Nova importação
import java.io.IOException;

@Configuration
@Slf4j // Adicionando log para melhor diagnóstico
public class FirebaseConfig {

    // Injeta o caminho ABSOLUTO definido no docker-compose.yml
    // Valor padrão é bom caso não seja executado via docker compose
    @Value("${FIREBASE_CREDENTIALS_PATH:/app/key.json}") // <--- NOVO VALOR PADRÃO
    private String firebaseCredentialsPath; // Variável de instância para guardar o caminho

    @PostConstruct
    public void initialize() throws IOException {
        if (FirebaseApp.getApps().isEmpty()) {

            log.info("Carregando credenciais do Firebase a partir do caminho: {}", firebaseCredentialsPath);

            try (FileInputStream serviceAccount = new FileInputStream(firebaseCredentialsPath)) {

                FirebaseOptions options = FirebaseOptions.builder()
                        // Usa o FileInputStream do arquivo montado (external file system)
                        .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                        .build();

                FirebaseApp.initializeApp(options);
                log.info("Firebase inicializado com sucesso.");

            } catch (IOException e) {
                log.error("Falha ao carregar credenciais do Firebase ou inicializar app.", e);
                throw new IOException("Verifique se firebase-credentials.json existe na raiz do projeto e tem permissão de leitura (chmod 644).", e);
            }
        }
    }
}