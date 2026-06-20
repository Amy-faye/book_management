package sn.iage.isi.repositories;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.EntityTransaction;
import sn.iage.isi.entities.Book;
import sn.iage.isi.entities.Category;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

public class BookRepository {

    EntityManager em = JpaUtil.getEntityManager();

    // =========================================================
    //  CREATE
    // =========================================================

    public Book createBook(Book book) {
        EntityTransaction tx = em.getTransaction();
        Book b = Book.builder()
                .isbn(generateIsbn())
                .title(book.getTitle())
                .author(book.getAuthor())
                .publicationYear(book.getPublicationYear())
                .countPages(book.getCountPages())
                .category(book.getCategory())
                .build();
        b.setUserCreated("admin");
        b.setUserUpdated("admin");
        try {
            tx.begin();
            em.persist(b);
            tx.commit();
        } catch (Exception e) {
            tx.rollback();
            throw e;
        }
        return b;
    }

    // =========================================================
    //  READ
    // =========================================================

    public List<Book> listAllBooks() {
        return em
                .createQuery("SELECT b FROM Book b ORDER BY b.title ASC", Book.class)
                .getResultList();
    }

    public Book findBookById(int id) {
        Book book = em.find(Book.class, id);
        if (book == null)
            throw new EntityNotFoundException("Book not found with id: " + id);
        return book;
    }

    public Book findBookByIsbn(String isbn) {
        List<Book> results = em
                .createQuery("SELECT b FROM Book b WHERE b.isbn = :isbn", Book.class)
                .setParameter("isbn", isbn)
                .getResultList();
        if (results.isEmpty())
            throw new EntityNotFoundException("Book not found with ISBN: " + isbn);
        return results.get(0);
    }

    // =========================================================
    //  UPDATE
    // =========================================================

    public Book updateBook(int id, Book newBook) {
        EntityTransaction tx = em.getTransaction();
        Book book = findBookById(id);
        book.setTitle(newBook.getTitle());
        book.setAuthor(newBook.getAuthor());
        book.setPublicationYear(newBook.getPublicationYear());
        book.setCountPages(newBook.getCountPages());
        book.setCategory(newBook.getCategory());
        book.setUserUpdated("admin");
        try {
            tx.begin();
            em.merge(book);
            tx.commit();
        } catch (Exception e) {
            tx.rollback();
            throw e;
        }
        return book;
    }

    // =========================================================
    //  DELETE
    // =========================================================

    public void deleteBook(int id) {
        EntityTransaction tx = em.getTransaction();
        Book book = findBookById(id);
        try {
            tx.begin();
            em.remove(book);
            tx.commit();
        } catch (Exception e) {
            tx.rollback();
            throw e;
        }
    }

    // =========================================================
    //  SEARCH / FILTER
    // =========================================================

    public List<Book> listeBooksByCategory(String categoryName) {
        return em
                .createQuery(
                        "SELECT b FROM Book b WHERE LOWER(b.category.name) = :catName ORDER BY b.title ASC",
                        Book.class)
                .setParameter("catName", categoryName.toLowerCase())
                .getResultList();
    }

    public List<Book> searchBooksByTitle(String keyword) {
        return em
                .createQuery(
                        "SELECT b FROM Book b WHERE LOWER(b.title) LIKE :kw ORDER BY b.title ASC",
                        Book.class)
                .setParameter("kw", "%" + keyword.toLowerCase() + "%")
                .getResultList();
    }

    public List<Book> searchBooksByAuthor(String keyword) {
        return em
                .createQuery(
                        "SELECT b FROM Book b WHERE LOWER(b.author) LIKE :kw ORDER BY b.author ASC",
                        Book.class)
                .setParameter("kw", "%" + keyword.toLowerCase() + "%")
                .getResultList();
    }

    public List<Book> searchBooksAfterYear(int year) {
        return em
                .createQuery(
                        "SELECT b FROM Book b WHERE b.publicationYear > :year ORDER BY b.publicationYear ASC",
                        Book.class)
                .setParameter("year", year)
                .getResultList();
    }

    // =========================================================
    //  COUNT
    // =========================================================

    /**
     * Retourne le nombre de livres par catégorie sous la forme :
     * { "Roman" -> 5, "Science" -> 3, ... }
     */
    public Map<String, Long> countBooksByCategory() {
        List<Object[]> rows = em
                .createQuery(
                        "SELECT b.category.name, COUNT(b.id) FROM Book b GROUP BY b.category.name",
                        Object[].class)
                .getResultList();
        return rows.stream()
                .collect(Collectors.toMap(
                        r -> (String) r[0],
                        r -> (Long) r[1]
                ));
    }

    public long countAllBooks() {
        return em
                .createQuery("SELECT COUNT(b.id) FROM Book b", Long.class)
                .getSingleResult();
    }

    // =========================================================
    //  ISBN GENERATION (méthodes privées fournies)
    // =========================================================

    private String generateIsbn() {
        // Préfixe ISBN-13 : 978 ou 979
        String[] prefixes = {"978", "979"};
        Random random = new Random();

        String prefix    = prefixes[random.nextInt(2)];
        String group     = String.valueOf(random.nextInt(2));
        String publisher = String.format("%04d", random.nextInt(10000));
        String title     = String.format("%04d", random.nextInt(10000));

        String base      = prefix + group + publisher + title;   // 12 chiffres
        int checkDigit   = computeIsbn13CheckDigit(base);

        // Format lisible : 978-X-XXXX-XXXX-X
        return String.format("%s-%s-%s-%s-%d",
                prefix, group, publisher, title, checkDigit);
    }

    private int computeIsbn13CheckDigit(String base12) {
        int sum = 0;
        for (int i = 0; i < 12; i++) {
            int digit = Character.getNumericValue(base12.charAt(i));
            sum += (i % 2 == 0) ? digit : digit * 3;
        }
        int remainder = sum % 10;
        return remainder == 0 ? 0 : 10 - remainder;
    }
}
