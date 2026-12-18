package com.tenpearls.contactmanagement.contact.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.entity.EmailLabel;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContactServiceGetTest {

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    @Test
    void returnsTheContactWithItsEmailsWhenItBelongsToTheCaller() {
        Contact contact = new Contact(new User("owner@example.com", null, "hash"), "Ali", "Khan", "Engineer");
        contact.addEmail("ali@work.example.com", EmailLabel.WORK);
        when(contactRepository.findByIdAndOwnerId(11L, 7L)).thenReturn(Optional.of(contact));

        ContactResponse response = contactService.get(7L, 11L);

        assertThat(response.firstName()).isEqualTo("Ali");
        assertThat(response.title()).isEqualTo("Engineer");
        assertThat(response.emails()).hasSize(1);
    }

    @Test
    void aContactThatIsNotTheCallersOrDoesNotExistGivesTheSame404() {
        when(contactRepository.findByIdAndOwnerId(11L, 7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contactService.get(7L, 11L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Contact not found");

        // The plain findById (which ignores the owner) must never be used for this.
        verify(contactRepository, never()).findById(any());
    }
}