package com.tenpearls.contactmanagement.contact.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tenpearls.contactmanagement.common.response.PageResponse;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.user.entity.User;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class ContactServiceListTest {

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    private static PageImpl<Contact> emptyPage() {
        return new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
    }

    @Test
    void aBlankSearchListsAllOfTheCallersContacts() {
        Contact ali = new Contact(new User("owner@example.com", null, "hash"), "Ali", "Khan", null);
        when(contactRepository.findByOwnerId(eq(7L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(ali), PageRequest.of(0, 10), 1));

        PageResponse<ContactResponse> response = contactService.list(7L, "   ", 0, 10);

        assertThat(response.content()).extracting(ContactResponse::lastName).containsExactly("Khan");
        assertThat(response.page()).isZero();
        assertThat(response.size()).isEqualTo(10);
        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.totalPages()).isEqualTo(1);
        verify(contactRepository, never()).search(any(), any(), any());
    }

    @Test
    void theSearchTextBecomesALowerCaseContainsPattern() {
        when(contactRepository.search(eq(7L), eq("%ali%"), any(Pageable.class))).thenReturn(emptyPage());

        contactService.list(7L, " Ali ", 0, 10);

        verify(contactRepository).search(eq(7L), eq("%ali%"), any(Pageable.class));
        verify(contactRepository, never()).findByOwnerId(any(), any());
    }

    @Test
    void wildcardCharactersInTheSearchAreEscapedSoTheyMatchLiterally() {
        // Typed by the user: 50%_\   Expected pattern: %50\%\_\\%
        when(contactRepository.search(eq(7L), eq("%50\\%\\_\\\\%"), any(Pageable.class)))
                .thenReturn(emptyPage());

        contactService.list(7L, "50%_\\", 0, 10);

        verify(contactRepository).search(eq(7L), eq("%50\\%\\_\\\\%"), any(Pageable.class));
    }

    @Test
    void pageAndSizeAreKeptInSafeLimitsAndTheOrderIsByName() {
        when(contactRepository.findByOwnerId(eq(7L), any(Pageable.class))).thenReturn(emptyPage());

        contactService.list(7L, null, -3, 1000);
        contactService.list(7L, null, 2, 0);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(contactRepository, times(2)).findByOwnerId(eq(7L), pageable.capture());
        Pageable first = pageable.getAllValues().get(0);
        Pageable second = pageable.getAllValues().get(1);
        assertThat(first.getPageNumber()).isZero();
        assertThat(first.getPageSize()).isEqualTo(50);
        assertThat(first.getSort()).isEqualTo(Sort.by("lastName", "firstName", "id"));
        assertThat(second.getPageNumber()).isEqualTo(2);
        assertThat(second.getPageSize()).isEqualTo(1);
    }
}