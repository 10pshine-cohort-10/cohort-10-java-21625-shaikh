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
import com.tenpearls.contactmanagement.contact.dto.CreateContactRequest;
import com.tenpearls.contactmanagement.contact.dto.EmailRequest;
import com.tenpearls.contactmanagement.contact.dto.EmailResponse;
import com.tenpearls.contactmanagement.contact.dto.PhoneRequest;
import com.tenpearls.contactmanagement.contact.dto.PhoneResponse;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContactServiceCreateTest {

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    @Test
    void createsAContactOwnedByTheCallerWithTrimmedNamesEmailsAndPhones() {
        User owner = new User("owner@example.com", null, "hash");
        when(userRepository.findById(7L)).thenReturn(Optional.of(owner));
        when(contactRepository.save(any(Contact.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CreateContactRequest request = new CreateContactRequest(
                "  Ali ", " Khan", " Engineer ",
                List.of(new EmailRequest("ali@work.example.com", EmailLabel.WORK)),
                List.of(new PhoneRequest("+923001234567", PhoneLabel.PERSONAL)));

        ContactResponse response = contactService.create(7L, request);

        ArgumentCaptor<Contact> saved = ArgumentCaptor.forClass(Contact.class);
        verify(contactRepository).save(saved.capture());
        assertThat(saved.getValue().getOwner()).isSameAs(owner);
        assertThat(response.firstName()).isEqualTo("Ali");
        assertThat(response.lastName()).isEqualTo("Khan");
        assertThat(response.title()).isEqualTo("Engineer");
        assertThat(response.emails())
                .extracting(EmailResponse::address, EmailResponse::label)
                .containsExactly(tuple("ali@work.example.com", EmailLabel.WORK));
        assertThat(response.phones())
                .extracting(PhoneResponse::number, PhoneResponse::label)
                .containsExactly(tuple("+923001234567", PhoneLabel.PERSONAL));
    }

    @Test
    void missingListsAndABlankTitleAreAllowed() {
        User owner = new User("owner@example.com", null, "hash");
        when(userRepository.findById(7L)).thenReturn(Optional.of(owner));
        when(contactRepository.save(any(Contact.class))).thenAnswer(invocation -> invocation.getArgument(0));
        CreateContactRequest request = new CreateContactRequest("Sara", "Ahmed", "   ", null, null);

        ContactResponse response = contactService.create(7L, request);

        assertThat(response.title()).isNull();
        assertThat(response.emails()).isEmpty();
        assertThat(response.phones()).isEmpty();
    }

    @Test
    void aCallerWhoNoLongerExistsGets404AndNothingIsSaved() {
        when(userRepository.findById(7L)).thenReturn(Optional.empty());
        CreateContactRequest request = new CreateContactRequest("Ali", "Khan", null, null, null);

        assertThatThrownBy(() -> contactService.create(7L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found");

        verify(contactRepository, never()).save(any());
    }
}
