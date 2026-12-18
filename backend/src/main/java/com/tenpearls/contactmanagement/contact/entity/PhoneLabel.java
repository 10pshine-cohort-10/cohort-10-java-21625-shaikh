package com.tenpearls.contactmanagement.contact.entity;

/** What kind of number a phone is. Stored in the database as text, like {@link EmailLabel}. */
public enum PhoneLabel {
    WORK,
    HOME,
    PERSONAL,
    OTHER
}