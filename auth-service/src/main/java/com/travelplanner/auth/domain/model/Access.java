package com.travelplanner.auth.domain.model;

import java.util.List;

public record Access(List<String> roles, List<String> permissions) {}
