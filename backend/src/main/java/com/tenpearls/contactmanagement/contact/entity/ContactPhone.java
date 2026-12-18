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
 * One phone number of a contact. A contact can have several, each with a label.
 * Created through {@link Contact#addPhone(String, PhoneLabel)}, never on its own.
 */
@Entity
@Table(name = "phones", indexes = @Index(name = "ix_phones_contact_id", columnList = "contact_id"))
public class ContactPhone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contact_id", nullable = false)
    private Contact contact;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String number;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PhoneLabel label;

    /** Required by JPA. */
    protected ContactPhone() {
    }

    ContactPhone(Contact contact, String number, PhoneLabel label) {
        this.contact = contact;
        this.number = number;
        this.label = label;
    }

    public Long getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public PhoneLabel getLabel() {
        return label;
    }
}