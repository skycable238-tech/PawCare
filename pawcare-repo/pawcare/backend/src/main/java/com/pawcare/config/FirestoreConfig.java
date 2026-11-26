package com.pawcare.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import java.io.IOException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * With FIRESTORE_EMULATOR_HOST set, connects to the local emulator (no key needed).
 * Otherwise the Admin SDK reads the key file named by GOOGLE_APPLICATION_CREDENTIALS.
 */
@Configuration
@ConditionalOnProperty(name = "pawcare.persistence", havingValue = "firestore", matchIfMissing = true)
public class FirestoreConfig {

    @Bean
    public Firestore firestore() throws IOException {
        if (System.getenv("FIRESTORE_EMULATOR_HOST") != null) {
            // The client library reads the emulator address from the environment.
            return FirestoreOptions.newBuilder().setProjectId("demo-pawcare").build().getService();
        }
        if (FirebaseApp.getApps().isEmpty()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.getApplicationDefault())
                    .build();
            FirebaseApp.initializeApp(options);
        }
        return FirestoreClient.getFirestore();
    }
}
