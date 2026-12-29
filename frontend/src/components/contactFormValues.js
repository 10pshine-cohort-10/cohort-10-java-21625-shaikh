// Turns a contact, as the backend returns it, into the values the contact form starts with.
// The row keys are text built from the database ids ("email-7"). The form's own new rows get
// numbers, so the two kinds of key can never be the same.
export function toFormValues(contact) {
  return {
    firstName: contact.firstName,
    lastName: contact.lastName,
    title: contact.title ?? '',
    emails: contact.emails.map((email) => ({
      key: `email-${email.id}`,
      address: email.address,
      label: email.label,
    })),
    phones: contact.phones.map((phone) => ({
      key: `phone-${phone.id}`,
      number: phone.number,
      label: phone.label,
    })),
  }
}
