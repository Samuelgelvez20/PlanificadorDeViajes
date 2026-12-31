package com.travelplanner.auth.domain.model;

import java.util.UUID;

public record User(UUID id, String email, String passwordHash) {}
