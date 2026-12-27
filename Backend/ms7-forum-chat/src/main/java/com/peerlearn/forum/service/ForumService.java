package com.peerlearn.forum.service;

import com.peerlearn.forum.client.CourseGateway;
import com.peerlearn.forum.document.Answer;
import com.peerlearn.forum.document.Question;
import com.peerlearn.forum.dto.*;
import com.peerlearn.forum.exception.BadRequestException;
import com.peerlearn.forum.exception.ConflictException;
import com.peerlearn.forum.exception.ForbiddenException;
import com.peerlearn.forum.exception.ResourceNotFoundException;
import com.peerlearn.forum.mapper.ForumMapper;
import com.peerlearn.forum.repository.AnswerRepository;
import com.peerlearn.forum.repository.QuestionRepository;
import com.peerlearn.forum.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Set;

import static org.springframework.data.mongodb.core.query.Criteria.where;

@Service
@RequiredArgsConstructor
public class ForumService {

    private final QuestionRepository questions;
    private final AnswerRepository answers;
    private final CourseGateway courses;
    private final ForumMapper mapper;
    private final MongoTemplate mongo;

    /** L'administrateur modere le forum mais n'y pose pas de question. */
    public QuestionResponse ask(QuestionRequest request, CurrentUser user) {
        requireAccount(user);
        if (!user.hasAnyRole("STUDENT", "TEACHER")) {
            throw new ForbiddenException("Only students and teachers can ask a question");
        }
        if (!courses.courseExists(request.courseId())) {
            throw new BadRequestException("Course not found with id: " + request.courseId());
        }
        Question saved = questions.save(Question.builder()
            .title(request.title().trim())
            .content(request.content().trim())
            .authorId(user.userId())
            .courseId(request.courseId())
            .createdAt(now())
            .build());
        return mapper.toResponse(saved, 0);
    }

    public PageResponse<QuestionResponse> list(Long courseId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Question> found = courseId == null
            ? questions.findAll(pageable)
            : questions.findByCourseId(courseId, pageable);
        return new PageResponse<>(
            found.map(q -> mapper.toResponse(q, answers.countByQuestionId(q.getId()))).getContent(),
            page, size, found.getTotalElements(), found.getTotalPages());
    }

    public QuestionDetailResponse get(String id) {
        Question question = question(id);
        var list = answers.findByQuestionIdOrderByAcceptedDescVotesDescCreatedAtAsc(id)
            .stream().map(mapper::toResponse).toList();
        return new QuestionDetailResponse(mapper.toResponse(question, list.size()), list);
    }

    public AnswerResponse answer(String questionId, AnswerRequest request, CurrentUser user) {
        requireAccount(user);
        question(questionId);
        return mapper.toResponse(answers.save(Answer.builder()
            .questionId(questionId)
            .content(request.content().trim())
            .authorId(user.userId())
            .createdAt(now())
            .voterIds(Set.of())
            .build()));
    }

    /** Un seul vote par personne, jamais pour sa propre reponse : le controle et l'ajout se font en une operation atomique dans MongoDB. */
    public AnswerResponse vote(String answerId, CurrentUser user) {
        requireAccount(user);
        if (user.userId().equals(answerById(answerId).getAuthorId())) {
            throw new ForbiddenException("You cannot vote for your own answer");
        }
        Answer updated = mongo.findAndModify(
            Query.query(where("_id").is(answerId).and("voterIds").ne(user.userId())),
            new Update().addToSet("voterIds", user.userId()).inc("votes", 1),
            FindAndModifyOptions.options().returnNew(true), Answer.class);
        if (updated == null) {
            answerById(answerId);
            throw new ConflictException("You have already voted for this answer");
        }
        return mapper.toResponse(updated);
    }

    /** Seul l'auteur de la question choisit la reponse acceptee ; il n'y en a qu'une par question. */
    public AnswerResponse accept(String answerId, CurrentUser user) {
        requireAccount(user);
        Answer answer = answerById(answerId);
        if (!user.userId().equals(question(answer.getQuestionId()).getAuthorId())) {
            throw new ForbiddenException("Only the author of the question can accept an answer");
        }
        mongo.updateMulti(Query.query(where("questionId").is(answer.getQuestionId())
            .and("accepted").is(true).and("_id").ne(answerId)), Update.update("accepted", false), Answer.class);
        mongo.updateFirst(Query.query(where("_id").is(answerId)), Update.update("accepted", true), Answer.class);
        return mapper.toResponse(answerById(answerId));
    }

    public void delete(String questionId, CurrentUser user) {
        if (!user.hasAnyRole("TEACHER", "ADMIN")) {
            throw new ForbiddenException("Only teachers and administrators can delete a question");
        }
        question(questionId);
        questions.deleteById(questionId);
        answers.deleteByQuestionId(questionId);
    }

    private Question question(String id) {
        return questions.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Question not found with id: " + id));
    }

    private Answer answerById(String id) {
        return answers.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Answer not found with id: " + id));
    }

    static void requireAccount(CurrentUser user) {
        if (user.userId() == null || user.role() == null) {
            throw new ForbiddenException("The token carries no PeerLearn account");
        }
    }

    /** Heure UTC, a la milliseconde comme dans MongoDB. */
    static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MILLIS);
    }
}
