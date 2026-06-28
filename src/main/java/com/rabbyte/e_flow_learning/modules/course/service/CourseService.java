package com.rabbyte.e_flow_learning.modules.course.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.rabbyte.e_flow_learning.modules.course.dto.request.CreateCourseRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.request.UpdateCourseRequest;
import com.rabbyte.e_flow_learning.modules.course.dto.response.CourseResponse;
import com.rabbyte.e_flow_learning.modules.user.domain.User;

public interface CourseService {
    CourseResponse createCourse(CreateCourseRequest request, User currentUser);
    CourseResponse updateCourse(UUID id, UpdateCourseRequest request, User currentUser);
    void deleteCourse(UUID id, User currentUser);
    CourseResponse publishCourse(UUID id, User currentUser);
    CourseResponse archiveCourse(UUID id, User currentUser);
    CourseResponse getCourseById(UUID id, User currentUser);
    Page<CourseResponse> getPublishedCourses(Pageable pageable);
    Page<CourseResponse> getInstructorCourses(Pageable pageable, User currentUser);
}
