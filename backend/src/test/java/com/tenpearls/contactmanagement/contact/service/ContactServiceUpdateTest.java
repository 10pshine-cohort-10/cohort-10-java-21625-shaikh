package com.tenpearls.contactmanagement.contact.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.dto.EmailRequest;
import com.tenpearls.contactmanagement.contact.dto.EmailResponse;
import com.tenpearls.contactmanagement.contact.dto.PhoneRequest;
import com.tenpearls.contactmanagement.contact.dto.PhoneResponse;
import com.tenpearls.contactmanagement.contact.dto.UpdateContactRequest;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.EmailLabel;
import com.tenpearls.contactmanagement.contact.entity.PhoneLabel;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContactServiceUpdateTest {

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    private static Contact existingContact() {
        Contact contact = new Contact(new User("owner@example.com", null, "hash"), "Old", "Name", "Old title");
        contact.addEmail("old@example.com", EmailLabel.WORK);
        contact.addPhone("+923001111111", PhoneLabel.HOME);
        return contact;
    }

    @Test
    void replacesTheNamesTheTitleTheEmailsAndThePhones() {
        Contact contact = existingContact();
        when(contactRepository.findByIdAndOwnerIdForUpdate(11L, 7L)).thenReturn(Optional.of(contact));
        when(contactRepository.saveAndFlush(any(Contact.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UpdateContactRequest request = new UpdateContactRequest(
                "  Ali ", " Khan", " Manager ",
                List.of(new EmailRequest("new1@example.com", EmailLabel.PERSONAL),
                        new EmailRequest("new2@example.com", EmailLabel.OTHER)),
                List.of(new PhoneRequest("+923002222222", PhoneLabel.WORK)));

        ContactResponse response = contactService.update(7L, 11L, request);

        assertThat(response.firstName()).isEqualTo("Ali");
        assertThat(response.lastName()).isEqualTo("Khan");
        assertThat(response.title()).isEqualTo("Manager");
        assertThat(response.emails())
                .extracting(EmailResponse::address, EmailResponse::label)
                .containsExactly(
                        tuple("new1@example.com", EmailLabel.PERSONAL),
                        tuple("new2@example.com", EmailLabel.OTHER));
        assertThat(response.phones())
                .extracting(PhoneResponse::number, PhoneResponse::label)
                .containsExactly(tuple("+923002222222", PhoneLabel.WORK));
        verify(contactRepository).saveAndFlush(contact);
    }

    @Test
    void leftOutListsClearTheEmailsAndPhonesAndABlankTitleBecomesNoTitle() {
        Contact contact = existingContact();
        when(contactRepository.findByIdAndOwnerIdForUpdate(11L, 7L)).thenReturn(Optional.of(contact));
        when(contactRepository.saveAndFlush(any(Contact.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UpdateContactRequest request = new UpdateContactRequest("Ali", "Khan", "   ", null, null);

        ContactResponse response = contactService.update(7L, 11L, request);

        assertThat(response.title()).isNull();
        assertThat(response.emails()).isEmpty();
        assertThat(response.phones()).isEmpty();
    }

    @Test
    void aContactThatIsNotTheCallersOrDoesNotExistGives404AndNothingIsSaved() {
        when(contactRepository.findByIdAndOwnerIdForUpdate(11L, 7L)).thenReturn(Optional.empty());
        UpdateContactRequest request = new UpdateContactRequest("Ali", "Khan", null, null, null);

        assertThatThrownBy(() -> contactService.update(7L, 11L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Contact not found");

        verify(contactRepository, never()).saveAndFlush(any());
        verify(contactRepository, never()).save(any());
    }
}