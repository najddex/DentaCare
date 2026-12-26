package com.dentacare.ui;

import com.dentacare.exception.DentaCareException;

import javax.swing.SwingWorker;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Exécute un traitement (accès base de données, hachage BCrypt...) hors du thread d'interface
 * pour ne pas figer la fenêtre, puis rappelle l'interface avec le résultat ou l'erreur.
 */
final class UiTask {

    private UiTask() {
    }

    static <T> void executer(Callable<T> travail, Consumer<T> succes, Consumer<Throwable> echec) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return travail.call();
            }

            @Override
            protected void done() {
                try {
                    succes.accept(get());
                } catch (ExecutionException e) {
                    echec.accept(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    echec.accept(e);
                }
            }
        }.execute();
    }

    /** Message à afficher à l'utilisateur pour une erreur donnée. */
    static String message(Throwable t) {
        if (t instanceof DentaCareException) {
            return t.getMessage();
        }
        return "Erreur inattendue : " + t;
    }
}
