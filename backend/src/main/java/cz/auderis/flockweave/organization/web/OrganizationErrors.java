package cz.auderis.flockweave.organization.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Translates invalid organization operations into safe client errors. */
@RestControllerAdvice(assignableTypes = {ProjectController.class, ResearcherController.class})
public class OrganizationErrors {
    private static final Logger LOG = LoggerFactory.getLogger(OrganizationErrors.class);

    /** Reports an invalid organization operation without revealing stored data. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalidOperation(IllegalArgumentException exception) {
        LOG.warn("Organization operation rejected: invalid input or unavailable target");
        final ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "The request could not be completed. Check the name and selected records and try again.");
        problem.setTitle("Invalid organization request");
        return problem;
    }
}
