package tn.esprit.refood.articles.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.refood.articles.entity.*;
import tn.esprit.refood.articles.repository.*;

import java.time.LocalDateTime;

/**
 * Données de démonstration, ajoutées une seule fois au démarrage.
 * Si le premier article existe déjà, on ne fait rien : relancer ne crée pas de doublon.
 * Les auteurs et les lecteurs sont des comptes du realm Keycloak.
 */
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final String PREMIER_ARTICLE = "DLC ou DDM : comprendre les dates pour moins jeter";

    private final CategorieRepository categories;
    private final ArticleRepository articles;
    private final ArticleLikeRepository likes;
    private final CommentaireRepository commentaires;

    @Override
    @Transactional
    public void run(String... args) {
        Categorie gaspi = categorie("Anti-gaspillage", "Astuces pour réduire le gaspillage alimentaire");
        Categorie nutrition = categorie("Nutrition", "Équilibre alimentaire et bonnes pratiques");
        Categorie solidarite = categorie("Solidarité", "Actions et initiatives solidaires");
        Categorie ecologie = categorie("Écologie", "Alimentation durable et environnement");
        if (articles.existsByTitre(PREMIER_ARTICLE)) {
            return;
        }

        Article dates = article(PREMIER_ARTICLE, gaspi, "etiquette", 2, """
                Sur les emballages, deux mentions se ressemblent mais ne disent pas la même chose. Les confondre fait jeter chaque semaine des produits encore bons.

                La date limite de consommation, ou DLC, est écrite « à consommer jusqu'au ». Elle concerne les produits fragiles : viande, poisson, plats frais, certains produits laitiers. Après cette date, il ne faut plus les manger, car le risque pour la santé est réel.

                La date de durabilité minimale, ou DDM, est écrite « à consommer de préférence avant ». Elle concerne les pâtes, le riz, les conserves, le café ou les biscuits. Après cette date, le produit peut perdre un peu de goût ou de croquant, mais il reste consommable si l'emballage est intact.

                Le bon réflexe : rangez devant les produits dont la DLC approche, et regardez, sentez et goûtez les produits dont la DDM est dépassée avant de les jeter. Sur ReFood, les commerçants proposent souvent des lots proches de leur date : lisez la mention avant de réserver.""");
        Article frigo = article("Bien ranger son réfrigérateur pour garder ses aliments plus longtemps", gaspi, "frigo", 5, """
                Un réfrigérateur n'a pas la même température partout. Placer chaque aliment dans la bonne zone lui fait gagner plusieurs jours.

                La zone la plus froide, entre 0 et 4 degrés, accueille la viande, le poisson et les plats entamés. Selon les modèles, elle se trouve en bas ou en haut : la notice l'indique. Les yaourts et les fromages vont au milieu. Le bac protège les légumes du dessèchement. La porte, plus chaude, convient aux boissons, au beurre et aux sauces.

                Adoptez ensuite la règle du premier entré, premier sorti. Au retour des courses, avancez les anciens produits et placez les nouveaux derrière. Une boîte « à manger d'abord » bien visible fonctionne aussi très bien en famille.

                Enfin, tout ne va pas au froid. Les tomates, les bananes, les pommes de terre et les oignons se gardent mieux dans un endroit frais et sec, à l'abri de la lumière.""");
        Article pain = article("Pain rassis : sept idées pour ne plus en jeter", gaspi, "painrassis", 8, """
                Le pain est l'un des aliments les plus jetés dans les foyers. Pourtant, un pain dur n'est pas un pain perdu.

                Le plus rapide : passez-le sous l'eau une seconde, puis cinq minutes au four chaud. Il redevient croustillant, à condition de le manger aussitôt.

                En cuisine, il devient chapelure une fois mixé, croûtons avec un filet d'huile d'olive et de l'ail, ou pain perdu avec un œuf et un peu de lait. En Tunisie, le lablabi est la recette idéale : le pain rassis absorbe le bouillon de pois chiches sans se défaire. On peut aussi l'ajouter à une farce, à une soupe épaisse ou au fond d'un plat à gratin.

                Pour éviter le problème, congelez le pain le jour de l'achat, déjà tranché. Vous sortirez juste la quantité utile. En revanche, un pain qui porte des taches de moisissure doit être jeté en entier.""");
        Article compost = article("Composter en appartement, c'est possible", ecologie, "compost", 12, """
                Même en cuisinant tout, il reste des épluchures, du marc de café et des coquilles d'œufs. Les composter réduit le poids de la poubelle et nourrit les plantes.

                Sans jardin, un petit composteur de balcon ou un lombricomposteur suffit. L'équilibre est simple : une part de déchets humides, comme les épluchures, pour une part de matière sèche, comme du carton brun déchiré ou des feuilles mortes.

                Évitez la viande, le poisson, les produits laitiers et les plats gras : ils attirent les insectes et sentent mauvais. Si le compost sent fort, ajoutez de la matière sèche et aérez. S'il est trop sec, humidifiez légèrement.

                Comptez plusieurs mois avant d'obtenir un terreau brun et friable. Vous pouvez aussi vous regrouper entre voisins ou apporter vos épluchures à un jardin partagé.""");
        article("Congeler sans se tromper : le guide pratique", nutrition, "congelation", 15, """
                La congélation met les aliments en pause. Bien faite, elle conserve le goût et une grande partie des vitamines, et elle évite de cuisiner dans l'urgence.

                Congelez vite et en petites portions, dans des sachets vidés de leur air. Notez le contenu et la date. Les légumes se gardent mieux après un passage de deux minutes dans l'eau bouillante, puis dans l'eau froide.

                Certains aliments supportent mal le froid : les œufs en coquille, les salades, les concombres ou les sauces à la crème. À l'inverse, le pain, les herbes ciselées, les fruits mûrs et les plats en sauce s'y prêtent parfaitement.

                Décongelez au réfrigérateur, jamais sur le plan de travail. Et ne recongelez pas un produit cru décongelé, sauf si vous l'avez cuit entre-temps.""");
        Article don = article("Don alimentaire : comment ça se passe sur ReFood", solidarite, "don", 20, """
                Un commerçant a trop de pain en fin de journée. À quelques rues, une association prépare des repas. ReFood met les deux en relation.

                Tout commence par une offre : le commerçant décrit le produit, la quantité et la date limite. Une association dont le dossier a été vérifié par l'administrateur peut alors demander le don. Le commerçant accepte ou refuse, et le stock est réservé automatiquement.

                Les deux parties conviennent ensuite d'un créneau de retrait. Au moment de récupérer les produits, l'association contrôle l'état des emballages et la température des produits frais, puis marque le don comme reçu.

                Chaque étape est enregistrée. L'association peut ainsi suivre la quantité sauvée, et le commerçant sait que ses invendus ont été utiles.""");
        article("Fanes, épluchures, tiges : cuisinez tout le légume", nutrition, "fanes", 26, """
                Nous jetons souvent la partie la plus parfumée des légumes. Avec quelques habitudes, elle devient un repas.

                Les fanes de carottes et de radis se mixent en soupe avec une pomme de terre, ou en pesto avec de l'huile d'olive et quelques amandes. Les tiges de persil et de coriandre parfument un bouillon. Les côtes de blettes se cuisinent comme des légumes à part entière.

                Les épluchures de pommes de terre bien lavées, séchées et passées au four avec un peu de paprika donnent des chips croustillantes. Les cosses de petits pois font un excellent velouté.

                Deux précautions : choisissez des légumes peu traités et lavez-les soigneusement. Ne consommez ni les parties vertes des pommes de terre, ni les feuilles de rhubarbe et de tomate, qui sont toxiques.""");
        Article courses = article("Planifier ses repas en quinze minutes par semaine", gaspi, "courses", 33, """
                Le gaspillage commence souvent au moment des courses. Un peu d'organisation suffit à l'éviter, et le budget en profite aussi.

                Commencez par ouvrir le réfrigérateur et les placards. Notez les trois ou quatre produits à finir en priorité, et construisez les premiers repas de la semaine autour d'eux. Prévoyez aussi un repas « restes », par exemple une soupe, un tajine ou une omelette.

                Écrivez ensuite la liste, avec les quantités. Allez faire les courses sans avoir faim, et méfiez-vous des lots en promotion : trois salades achetées pour en manger une seule ne sont pas une économie.

                Sur ReFood, votre garde-manger peut faire une partie du travail. Ajoutez vos produits et leur date : le site propose des recettes adaptées et la liste de ce qui manque.""");

        // Le nombre de « j'aime » varie pour que le classement des articles populaires ait un sens
        aimer(dates, "citoyen1", "salma.b", "youssef.k", "ines.m", "nour.h", "association1");
        aimer(pain, "salma.b", "karim.z", "mehdi.s", "nour.h", "commercant1");
        aimer(frigo, "citoyen1", "ines.m", "karim.z");
        aimer(don, "association1", "commercant1", "mehdi.s", "youssef.k");
        aimer(compost, "nour.h", "salma.b");
        aimer(courses, "ines.m");

        commenter(dates, "salma.b", "Je jetais mes pâtes dès la date passée, merci pour l'explication !", 1);
        commenter(dates, "youssef.k", "Très clair. À afficher sur le frigo.", 1);
        commenter(pain, "nour.h", "Le lablabi avec du pain de la veille, c'est ce qu'on fait à la maison depuis toujours.", 6);
        commenter(pain, "karim.z", "J'ai testé les croûtons au four, très bon avec la soupe.", 4);
        commenter(frigo, "ines.m", "La boîte « à manger d'abord » a changé nos habitudes.", 3);
        commenter(don, "association1", "Le créneau de retrait nous évite beaucoup d'appels.", 15);
        commenter(compost, "mehdi.s", "Est-ce que le carton imprimé convient aussi ?", 9);
    }

    private Categorie categorie(String nom, String description) {
        return categories.findByNom(nom).orElseGet(() -> {
            Categorie c = new Categorie();
            c.setNom(nom);
            c.setDescription(description);
            return categories.save(c);
        });
    }

    private Article article(String titre, Categorie categorie, String photo, int ilYaJours, String contenu) {
        Article a = new Article();
        a.setTitre(titre);
        a.setContenu(contenu.strip());
        a.setCategorie(categorie);
        a.setUrlImage("/images/" + photo + ".jpg");
        a.setAuteurId("adminrefood");
        a.setStatut(StatutArticle.PUBLIE);
        a.setCreeLe(LocalDateTime.now().minusDays(ilYaJours));
        return articles.save(a);
    }

    private void aimer(Article article, String... utilisateurs) {
        for (String utilisateur : utilisateurs) {
            ArticleLike like = new ArticleLike();
            like.setArticle(article);
            like.setUtilisateurId(utilisateur);
            likes.save(like);
        }
    }

    private void commenter(Article article, String auteur, String texte, int ilYaJours) {
        Commentaire c = new Commentaire();
        c.setArticle(article);
        c.setAuteurId(auteur);
        c.setContenu(texte);
        c.setCreeLe(LocalDateTime.now().minusDays(ilYaJours));
        commentaires.save(c);
    }
}
