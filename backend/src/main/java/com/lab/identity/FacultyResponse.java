package com.lab.identity;

import java.util.List;

public record FacultyResponse(Long id, String name, List<DepartmentResponse> departments) {}
