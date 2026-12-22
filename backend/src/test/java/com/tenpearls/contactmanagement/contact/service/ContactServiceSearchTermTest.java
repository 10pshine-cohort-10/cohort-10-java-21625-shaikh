package com.tenpearls.contactmanagement.contact.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.tenpearls.contactmanagement.common.response.PageResponse;
import com.tenpearls.contactmanagement.contact.dto.ContactResponse;
import com.tenpearls.contactmanagement.contact.entity.Contact;
import com.tenpearls.contactmanagement.contact.repository.ContactRepository;
import com.tenpearls.contactmanagement.user.repository.UserRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class ContactServiceSearchTermTest {

    @Mock
    private ContactRepository contactRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ContactService contactService;

    @Test
    void anOpeningSquareBracketIsEscapedSoSqlServerMatchesItLiterally() {
        // Typed by the user: [ab]   Expected pattern: %\[ab]%   (only the opening bracket is escaped)
        when(contactRepository.search(eq(7L), eq("%\\[ab]%"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 10), 0));

        contactService.list(7L, "[ab]", 0, 10);

        verify(contactRepository).search(eq(7L), eq("%\\[ab]%"), any(Pageable.class));
    }

    @Test
    void aSearchAsLongAsTheLongestPossibleFullNameIsKeptWhole() {
        String fullName = "a".repeat(100) + " " + "b".repeat(100);
        when(contactRepository.search(eq(7L), eq("%" + fullName + "%"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.<Contact>of(), PageRequest.of(0, 10), 0));

        contactService.list(7L, fullName, 0, 10);

        verify(contactRepository).search(eq(7L), eq("%" + fullName + "%"), any(Pageable.class));
    }

    @Test
    void aSearchLongerThanAnyFullNameFindsNothingWithoutAskingTheDatabase() {
        String tooLong = "a".repeat(ContactService.MAX_SEARCH_LENGTH + 1);

        PageResponse<ContactResponse> response = contactService.list(7L, tooLong, 0, 10);

        assertThat(response.content()).isEmpty();
        assertThat(response.totalElements()).isZero();
        verifyNoInteractions(contactRepository);
    }
}