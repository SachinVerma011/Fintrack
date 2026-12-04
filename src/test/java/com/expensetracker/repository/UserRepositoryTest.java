package com.expensetracker.repository;

import com.expensetracker.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:fintrack_user_repository_test;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false"
})
@ActiveProfiles("test")
@DisplayName("FinTrack User Repository Tests")
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private DataSource dataSource;

    @BeforeEach
    void verifyDatabaseSafety() throws Exception {

        try (Connection connection = dataSource.getConnection()) {

            String url = connection.getMetaData().getURL();

            assertTrue(
                url.startsWith("jdbc:h2:mem:"),
                "Repository tests must use in-memory H2."
            );
        }
    }

    private User createUser(String name, String email) {

        User user = new User();

        user.setName(name);
        user.setEmail(email);
        user.setPassword("repository-test-password-placeholder");

        return user;
    }

    private User saveUser(String name, String email) {

        return userRepository.saveAndFlush(
            createUser(name, email)
        );
    }

    // TC01

    @Test
    @DisplayName("TC01 - Save user and generate ID")
    void shouldSaveUserAndGenerateId() {

        User user = saveUser(
            "Test User",
            "save@fintrack.example"
        );

        assertNotNull(user.getId());

        entityManager.clear();

        User stored = userRepository.findById(
            user.getId()
        ).orElseThrow();

        assertEquals("Test User", stored.getName());
        assertEquals("save@fintrack.example", stored.getEmail());

        assertEquals(
            "repository-test-password-placeholder",
            stored.getPassword()
        );
    }

    // TC02

    @Test
    @DisplayName("TC02 - Find existing user by email")
    void shouldFindUserByEmail() {

        User saved = saveUser(
            "Email User",
            "lookup@fintrack.example"
        );

        entityManager.clear();

        User found = userRepository.findByEmail(
            "lookup@fintrack.example"
        ).orElseThrow();

        assertEquals(saved.getId(), found.getId());
        assertEquals("Email User", found.getName());
    }

    // TC03

    @Test
    @DisplayName("TC03 - Unknown email returns empty")
    void shouldReturnEmptyForUnknownEmail() {

        assertTrue(
            userRepository.findByEmail(
                "unknown@fintrack.example"
            ).isEmpty()
        );
    }

    // TC04

    @Test
    @DisplayName("TC04 - Existing email returns true")
    void shouldDetectExistingEmail() {

        saveUser(
            "Existing User",
            "existing@fintrack.example"
        );

        assertTrue(
            userRepository.existsByEmail(
                "existing@fintrack.example"
            )
        );
    }

    // TC05

    @Test
    @DisplayName("TC05 - Unknown email returns false")
    void shouldReturnFalseForUnknownEmail() {

        assertFalse(
            userRepository.existsByEmail(
                "missing@fintrack.example"
            )
        );
    }

    // TC06

    @Test
    @DisplayName("TC06 - Reject duplicate email")
    void shouldRejectDuplicateEmail() {

        saveUser(
            "First User",
            "duplicate@fintrack.example"
        );

        User duplicate = createUser(
            "Second User",
            "duplicate@fintrack.example"
        );

        assertThrows(
            DataIntegrityViolationException.class,
            () -> userRepository.saveAndFlush(duplicate)
        );
    }

    // TC07

    @Test
    @DisplayName("TC07 - Update existing user")
    void shouldUpdateExistingUser() {

        User user = saveUser(
            "Original Name",
            "update@fintrack.example"
        );

        Long originalId = user.getId();

        user.setName("Updated Name");
        user.setEmail("updated@fintrack.example");

        userRepository.saveAndFlush(user);

        entityManager.clear();

        User updated = userRepository.findById(
            originalId
        ).orElseThrow();

        assertEquals(originalId, updated.getId());
        assertEquals("Updated Name", updated.getName());

        assertEquals(
            "updated@fintrack.example",
            updated.getEmail()
        );

        assertFalse(
            userRepository.existsByEmail(
                "update@fintrack.example"
            )
        );
    }

    // TC08

    @Test
    @DisplayName("TC08 - Delete existing user")
    void shouldDeleteExistingUser() {

        User user = saveUser(
            "Delete User",
            "delete@fintrack.example"
        );

        Long id = user.getId();

        userRepository.deleteById(id);
        userRepository.flush();

        entityManager.clear();

        assertFalse(userRepository.existsById(id));

        assertFalse(
            userRepository.existsByEmail(
                "delete@fintrack.example"
            )
        );
    }

    // TC09

    @Test
    @DisplayName("TC09 - Persist default user role")
    void shouldPersistDefaultUserRole() {

        User user = saveUser(
            "Role User",
            "role@fintrack.example"
        );

        entityManager.clear();

        User stored = userRepository.findById(
            user.getId()
        ).orElseThrow();

        assertEquals("ROLE_USER", stored.getRole());
    }

    // TC10

    @Test
    @DisplayName("TC10 - Find correct user among multiple users")
    void shouldFindCorrectUserAmongMultipleUsers() {

        User first = saveUser(
            "First User",
            "first@fintrack.example"
        );

        User second = saveUser(
            "Second User",
            "second@fintrack.example"
        );

        entityManager.clear();

        User foundFirst = userRepository.findByEmail(
            "first@fintrack.example"
        ).orElseThrow();

        User foundSecond = userRepository.findByEmail(
            "second@fintrack.example"
        ).orElseThrow();

        assertEquals(first.getId(), foundFirst.getId());
        assertEquals(second.getId(), foundSecond.getId());

        assertNotEquals(
            foundFirst.getId(),
            foundSecond.getId()
        );

        assertEquals("First User", foundFirst.getName());
        assertEquals("Second User", foundSecond.getName());
    }
}