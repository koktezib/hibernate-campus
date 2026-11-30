package ru.campus.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.campus.api.Requests.*;
import ru.campus.api.Views.*;
import ru.campus.domain.*;
import ru.campus.repository.*;
import java.util.*;
import java.time.Instant;

@Service
@Transactional
public class HomeworkService {
    private final Access access;
    private final LessonRepository lessons;
    private final AssignmentRepository tasks;
    private final SubmissionRepository works;

    public HomeworkService(Access access,
            LessonRepository lessons,
            AssignmentRepository tasks,
            SubmissionRepository works) {
        this.access = access;
        this.lessons = lessons;
        this.tasks = tasks;
        this.works = works;
    }

    public TaskItem assign(long lessonId, Task form) {
        Lesson lesson = Access.require(lessons.findById(lessonId), "Урок");
        access.teacher(lesson.getModule().getCourse(), form.teacherId());
        return TaskItem.of(tasks.save(lesson.addAssignment(form.title(), form.description(), form.dueAt(), form.maxScore())));
    }

    public WorkItem submit(long assignmentId, Work form) {
        Assignment task = Access.require(tasks.findById(assignmentId), "Задание");
        User student = access.participant(task.getLesson().getModule().getCourse(), form.studentId());
        if (works.existsByAssignmentIdAndStudentId(assignmentId, student.getId())) {
            throw new DomainError(DomainError.Kind.CONFLICT, "Решение уже отправлено");
        }
        Instant now = Instant.now();
        if (!now.isBefore(task.getDueAt())) {
            throw new DomainError(DomainError.Kind.CONFLICT, "Срок сдачи истёк");
        }
        return WorkItem.of(works.save(new Submission(task, student, form.content(), now)));
    }

    public WorkItem grade(long id, Grade form) {
        Submission work = Access.require(works.findById(id), "Решение");
        Assignment task = work.getAssignment();
        access.teacher(task.getLesson().getModule().getCourse(), form.teacherId());
        if (form.score() < 0 || form.score() > task.getMaxScore()) {
            throw new DomainError(DomainError.Kind.INVALID, "Оценка за пределами шкалы задания");
        }
        work.grade(form.score(), form.feedback());
        return WorkItem.of(work);
    }

    @Transactional(readOnly = true)
    public List<WorkItem> inbox(long assignmentId) {
        Access.require(tasks.findById(assignmentId), "Задание");
        return works.findByAssignmentIdOrderById(assignmentId).stream().map(WorkItem::of).toList();
    }

    @Transactional(readOnly = true)
    public List<WorkItem> portfolio(long studentId) {
        access.user(studentId, Role.STUDENT);
        return works.findByStudentIdOrderById(studentId).stream().map(WorkItem::of).toList();
    }
}
