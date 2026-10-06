package ru.dobryaki.dymsher.security;

import ru.dobryaki.dymsher.shared.model.Role;

/** Authenticated actor context shared by client, partner and administrator controllers. */
public record ActorContext(long id, Role role, String partnerPointCode) {
}
