package com.tenpearls.contactmanagement.contact.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tenpearls.contactmanagement.common.exception.ResourceNotFoundException;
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
class ContactServiceDeleteTest {

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    @Test
    void deletesTheContactWhenItBelongsToTheCaller() {
        Contact contact = new Contact(new User("owner@example.com", null, "hash"), "Ali", "Khan", null);
        when(contactRepository.findByIdAndOwnerIdForUpdate(11L, 7L)).thenReturn(Optional.of(contact));

        contactService.delete(7L, 11L);

        verify(contactRepository).delete(contact);
    }

    @Test
    void aContactThatIsNotTheCallersOrDoesNotExistGives404AndNothingIsDeleted() {
        when(contactRepository.findByIdAndOwnerIdForUpdate(11L, 7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contactService.delete(7L, 11L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Contact not found");

        verify(contactRepository, never()).delete(any(Contact.class));
        verify(contactRepository, never()).deleteById(any());
    }
}