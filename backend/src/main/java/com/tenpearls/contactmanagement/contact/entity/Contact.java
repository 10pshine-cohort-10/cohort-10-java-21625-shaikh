package com.tenpearls.contactmanagement.contact.entity;

import com.tenpearls.contactmanagement.user.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.hibernate.annotations.BatchSize;

/**
 * A person in a user's address book. Every contact belongs to exactly one user (the owner),
 * and has a first name, a last name, an optional title, and any number of emails and phones.
 * Saving or deleting a contact also saves or deletes its emails and phones.
 */
@Entity
@Table(name = "contacts", indexes = @Index(name = "ix_contacts_user_id", columnList = "user_id"))
public class Contact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User owner;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(length = 100)
    private String title;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // BatchSize: when a page of contacts is listed, load the emails (and phones) of up to 50
    // contacts with ONE query instead of one query per contact.
    @OneToMany(mappedBy = "contact", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<ContactEmail> emails = new ArrayList<>();

    @OneToMany(mappedBy = "contact", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    @BatchSize(size = 50)
    private List<ContactPhone> phones = new ArrayList<>();

    /** Required by JPA. Application code should use the other constructor. */
    protected Contact() {
    }

    public Contact(User owner, String firstName, String lastName, String title) {
        this.owner = owner;
        this.firstName = firstName;
        this.lastName = lastName;
        this.title = title;
        this.createdAt = Instant.now();
    }

    /** Overwrites the names and the title. The owner and the creation time never change. */
    public void changeDetails(String firstName, String lastName, String title) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.title = title;
    }

    public void addEmail(String address, EmailLabel label) {
        emails.add(new ContactEmail(this, address, label));
    }

    public void addPhone(String number, PhoneLabel label) {
        phones.add(new ContactPhone(this, number, label));
    }

    /** Removes all emails; their rows are deleted from the database when the contact is saved. */
    public void clearEmails() {
        emails.clear();
    }

    /** Removes all phones; their rows are deleted from the database when the contact is saved. */
    public void clearPhones() {
        phones.clear();
    }

    public Long getId() {
        return id;
    }

    public User getOwner() {
        return owner;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getTitle() {
        return title;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** A read-only view: changes go through {@link #addEmail(String, EmailLabel)}. */
    public List<ContactEmail> getEmails() {
        return Collections.unmodifiableList(emails);
    }

    /** A read-only view: changes go through {@link #addPhone(String, PhoneLabel)}. */
    public List<ContactPhone> getPhones() {
        return Collections.unmodifiableList(phones);
    }
}