package com.tenpearls.contactmanagement.contact.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tenpearls.contactmanagement.common.exception.ConflictException;
import com.tenpearls.contactmanagement.contact.dto.CreateContactRequest;
import com.tenpearls.contactmanagement.contact.entity.Contact;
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
class ContactServiceLimitTest {

    private static final CreateContactRequest REQUEST =
            new CreateContactRequest("Ali", "Khan", null, null, null);

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    @Test
    void aUserWhoAlreadyHasTheMaximumGets409AndNothingIsSaved() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(new User("owner@example.com", null, "hash")));
        when(contactRepository.countByOwnerId(7L)).thenReturn((long) ContactService.MAX_CONTACTS_PER_USER);

        assertThatThrownBy(() -> contactService.create(7L, REQUEST))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("at most " + ContactService.MAX_CONTACTS_PER_USER);

        verify(contactRepository, never()).save(any());
    }

    @Test
    void aUserOneBelowTheMaximumCanStillCreateAContact() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(new User("owner@example.com", null, "hash")));
        when(contactRepository.countByOwnerId(7L)).thenReturn(ContactService.MAX_CONTACTS_PER_USER - 1L);
        when(contactRepository.save(any(Contact.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(contactService.create(7L, REQUEST).firstName()).isEqualTo("Ali");
    }
}
