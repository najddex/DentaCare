package com.dentacare.config;

import com.dentacare.security.Session;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Conteneur d'inversion de contrôle (IoC) écrit à la main avec l'API Reflection, sans framework.
 *
 * <p>Principe : les noms de classes des DAO et des services sont lus dans application.properties
 * (clés {@code dao.*} et {@code service.*}). Pour chacune, le contexte
 * <ol>
 *   <li>charge la classe avec {@link Class#forName(String)} ;</li>
 *   <li>choisit un constructeur dont tous les paramètres sont déjà disponibles ;</li>
 *   <li>l'appelle avec {@link Constructor#newInstance(Object...)} (injection par constructeur) ;</li>
 *   <li>enregistre l'objet sous sa classe ET sous toutes les interfaces qu'il implémente.</li>
 * </ol>
 * Le code applicatif demande ensuite un composant par son interface : {@code getBean(PatientDao.class)}.
 */
public final class ApplicationContext {

    private static ApplicationContext instance;

    private final Map<Class<?>, Object> beans = new HashMap<>();

    private ApplicationContext(Properties props) {
        beans.put(Session.class, new Session());
        List<String> cles = new ArrayList<>(props.stringPropertyNames());
        // l'ordre de déclaration compte : DAO avant services, puis ordre alphabétique stable
        cles.removeIf(c -> !c.startsWith("dao.") && !c.startsWith("service."));
        cles.sort((a, b) -> {
            int ra = a.startsWith("dao.") ? 0 : 1;
            int rb = b.startsWith("dao.") ? 0 : 1;
            return ra != rb ? Integer.compare(ra, rb) : Integer.compare(position(a), position(b));
        });
        for (String cle : cles) {
            enregistrer(cle, props.getProperty(cle).trim());
        }
    }

    /** Ordre de création des services : un service peut dépendre des précédents. */
    private static int position(String cle) {
        String[] ordre = {"service.authService", "service.patientService", "service.agendaService",
                "service.financeService", "service.statistiqueService",
                "service.odontogrammeService"};
        for (int i = 0; i < ordre.length; i++) {
            if (ordre[i].equals(cle)) {
                return i;
            }
        }
        return 100;
    }

    public static synchronized ApplicationContext getInstance() {
        if (instance == null) {
            instance = new ApplicationContext(AppConfig.charger());
        }
        return instance;
    }

    /** Retourne le composant enregistré sous cette classe ou cette interface. */
    public <T> T getBean(Class<T> type) {
        Object bean = beans.get(type);
        if (bean == null) {
            for (Object candidat : beans.values()) {
                if (type.isInstance(candidat)) {
                    bean = candidat;
                    break;
                }
            }
        }
        if (bean == null) {
            throw new IllegalStateException("Aucun composant de type " + type.getName()
                    + " n'est déclaré dans application.properties");
        }
        return type.cast(bean);
    }

    // ------------------------------------------------------------------ Reflection

    private void enregistrer(String cle, String nomClasse) {
        try {
            Class<?> classe = Class.forName(nomClasse);
            Constructor<?> constructeur = choisirConstructeur(classe);
            Class<?>[] types = constructeur.getParameterTypes();
            Object[] arguments = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                arguments[i] = getBean(types[i]);
            }
            Object objet = constructeur.newInstance(arguments);
            beans.put(classe, objet);
            enregistrerInterfaces(classe, objet);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Classe introuvable pour " + cle + " : " + nomClasse
                    + " (vérifiez application.properties)", e);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Création impossible du composant " + cle + " (" + nomClasse + ")", e);
        }
    }

    /** Constructeur public résoluble ayant le plus de paramètres (tous doivent être des composants déjà créés). */
    private Constructor<?> choisirConstructeur(Class<?> classe) {
        Constructor<?> meilleur = null;
        for (Constructor<?> c : classe.getConstructors()) {
            boolean resoluble = true;
            for (Class<?> parametre : c.getParameterTypes()) {
                try {
                    getBean(parametre);
                } catch (IllegalStateException e) {
                    resoluble = false;
                    break;
                }
            }
            if (resoluble && (meilleur == null || c.getParameterCount() > meilleur.getParameterCount())) {
                meilleur = c;
            }
        }
        if (meilleur == null) {
            throw new IllegalStateException("Aucun constructeur utilisable pour " + classe.getName()
                    + " : une dépendance est absente ou déclarée trop tard dans application.properties");
        }
        return meilleur;
    }

    private void enregistrerInterfaces(Class<?> classe, Object objet) {
        for (Class<?> c = classe; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Class<?> interf : c.getInterfaces()) {
                beans.putIfAbsent(interf, objet);
                enregistrerInterfaces(interf, objet);
            }
        }
    }
}
