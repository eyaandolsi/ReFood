package tn.esprit.refood.intelligence.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import tn.esprit.refood.intelligence.IntelligenceApplication;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Service pour lancer le service Python ML comme sous-processus.
 */
@Service
public class PythonService {

    private static final Logger logger = LoggerFactory.getLogger(PythonService.class);

    @Value("${ml.service.python.path:src/main/python/main.py}")
    private String pythonScriptPath;

    @Value("${ml.service.python.enabled:true}")
    private boolean enabled;

    private Process pythonProcess;

    @PostConstruct
    public void startPythonService() {
        if (!enabled) {
            logger.info("Service Python ML désactivé");
            return;
        }

        java.io.File script = resolveScript();
        if (script == null) {
            logger.error("Script Python introuvable. Cherché: {}", pythonScriptPath);
            return;
        }

        try {
            logger.info("Démarrage du service Python ML: {}", script.getAbsolutePath());

            ProcessBuilder pb = new ProcessBuilder("python", script.getAbsolutePath());
            pb.inheritIO();

            pythonProcess = pb.start();

            // Attendre que le service démarre
            Thread.sleep(5000);

            if (pythonProcess.isAlive()) {
                logger.info("Service Python ML démarré avec succès (PID: {})", pythonProcess.pid());
            } else {
                logger.error("Service Python ML s'est arrêté immédiatement");
            }
        } catch (IOException e) {
            logger.error("Erreur lors du lancement du service Python: {}", e.getMessage());
        } catch (InterruptedException e) {
            logger.error("Interruption lors de l'attente du démarrage Python");
            Thread.currentThread().interrupt();
        }
    }

    @PreDestroy
    public void stopPythonService() {
        if (pythonProcess != null && pythonProcess.isAlive()) {
            logger.info("Arrêt du service Python ML...");
            pythonProcess.destroy();
            try {
                if (!pythonProcess.waitFor(5, TimeUnit.SECONDS)) {
                    pythonProcess.destroyForcibly();
                }
            } catch (InterruptedException e) {
                pythonProcess.destroyForcibly();
                Thread.currentThread().interrupt();
            }
            logger.info("Service Python ML arrêté");
        }
    }

    private java.io.File resolveScript() {
        // 1) Chemin depuis la config (relatif au répertoire de travail)
        String[] candidates = {
                pythonScriptPath,
                "MS06/" + pythonScriptPath,
                "Backend/MS06/" + pythonScriptPath,
                "ReFood/Backend/MS06/" + pythonScriptPath,
                "src/main/python/main.py",
                "MS06/src/main/python/main.py",
                "Backend/MS06/src/main/python/main.py",
                "ReFood/Backend/MS06/src/main/python/main.py"
        };
        for (String path : candidates) {
            java.io.File f = new java.io.File(path);
            if (f.exists()) {
                return f;
            }
        }

        // 2) Depuis l'emplacement des classes compilées : .../MS06/target/classes → remonter à MS06/
        try {
            java.net.URL location = IntelligenceApplication.class
                    .getProtectionDomain().getCodeSource().getLocation();
            java.io.File classesDir = new java.io.File(location.toURI());
            // classesDir = .../MS06/target/classes → parent = target → parent = MS06
            java.io.File moduleDir = classesDir.getParentFile().getParentFile();
            java.io.File script = new java.io.File(moduleDir, "src/main/python/main.py");
            if (script.exists()) {
                return script;
            }
        } catch (Exception e) {
            logger.warn("Impossible de résoudre le script Python via classpath: {}", e.getMessage());
        }

        return null;
    }

    public boolean isRunning() {
        return pythonProcess != null && pythonProcess.isAlive();
    }
}
