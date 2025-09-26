package com.example.ddex_project.config;

import com.example.ddex_project.service.DdexParserService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Component
public class DdexFileWatcher {

    private final DdexParserService parserService;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private WatchService watchService;
    private Path watchDir;

    // Make the watch directory configurable with a sensible default
    @Value("${ddex.inbox.path:${user.home}/ddex-inbox}")
    private String inboxPath;

    public DdexFileWatcher(DdexParserService parserService) {
        this.parserService = parserService;
    }

    @PostConstruct
    public void start() {
        try {
            watchDir = Paths.get(inboxPath);

            // Create directory if it doesn't exist
            if (!Files.exists(watchDir)) {
                try {
                    Files.createDirectories(watchDir);
                    System.out.println("Created DDEX inbox directory: " + watchDir.toAbsolutePath());
                } catch (IOException e) {
                    System.err.println("Failed to create directory " + watchDir + ": " + e.getMessage());
                    System.err.println("DDEX file watcher will not be active. You can still use the upload API.");
                    return; // Exit gracefully without starting the watcher
                }
            }

            watchService = FileSystems.getDefault().newWatchService();
            watchDir.register(watchService, StandardWatchEventKinds.ENTRY_CREATE);

            executor.submit(this::processEvents);
            System.out.println("DDEX file watcher started, monitoring: " + watchDir.toAbsolutePath());

        } catch (IOException e) {
            System.err.println("Failed to start DDEX file watcher: " + e.getMessage());
            System.err.println("File watching disabled. Upload API will still work.");
        }
    }

    private void processEvents() {
        while (!Thread.currentThread().isInterrupted() && watchService != null) {
            try {
                WatchKey key = watchService.take(); // blocks until event
                for (WatchEvent<?> event : key.pollEvents()) {
                    if (event.kind() == StandardWatchEventKinds.OVERFLOW) continue;

                    Path fileName = (Path) event.context();
                    Path fullPath = watchDir.resolve(fileName);

                    if (fileName.toString().endsWith(".xml")) {
                        // Add a small delay to ensure file is fully written
                        Thread.sleep(100);

                        try (var in = Files.newInputStream(fullPath)) {
                            parserService.parseAndSave(in);
                            System.out.println("Successfully ingested: " + fileName);
                        } catch (Exception ex) {
                            System.err.println("Error processing file " + fileName + ": " + ex.getMessage());
                            ex.printStackTrace();
                        }
                    }
                }

                boolean valid = key.reset();
                if (!valid) {
                    break; // Directory is no longer accessible
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                System.err.println("Error in file watcher: " + e.getMessage());
            }
        }
    }

    @PreDestroy
    public void stop() {
        try {
            if (watchService != null) {
                watchService.close();
            }
        } catch (IOException e) {
            System.err.println("Error closing watch service: " + e.getMessage());
        }

        executor.shutdownNow();
        System.out.println("DDEX file watcher stopped");
    }
}