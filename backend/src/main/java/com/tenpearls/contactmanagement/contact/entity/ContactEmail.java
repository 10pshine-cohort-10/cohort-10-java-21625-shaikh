package com.tenpearls.contactmanagement.contact.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * One email address of a contact. A contact can have several, each with a label.
 * Created through {@link Contact#addEmail(String, EmailLabel)}, never on its own.
 */
@Entity
@Table(name = "emails", indexes = @Index(name = "ix_emails_contact_id", columnList = "contact_id"))
public class ContactEmail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contact_id", nullable = false)
    private Contact contact;

    @Column(name = "email_address", nullable = false, length = 254)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmailLabel label;

    /** Required by JPA. */
    protected ContactEmail() {
    }

    ContactEmail(Contact contact, String address, EmailLabel label) {
        this.contact = contact;
        this.address = address;
        this.label = label;
    }

    public Long getId() {
        return id;
    }

    public String getAddress() {
        return address;
    }

    public EmailLabel getLabel() {
        return label;
    }
}