package hr.fer.helpster.models;

/**
 * Query object for ticket listing.
 * projectId = 0 means "all projects the current user is allocated to".
 */
public record GetTicketsRequest(long projectId) {}


