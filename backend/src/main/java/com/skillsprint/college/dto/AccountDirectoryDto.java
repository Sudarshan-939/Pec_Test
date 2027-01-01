package com.skillsprint.college.dto;
import java.util.List;
/** Principal-only account directory. No authentication material or private extra fields. */
public record AccountDirectoryDto(List<PublicUserDto> students,List<PublicUserDto> mentors,List<PublicUserDto> hods){}
