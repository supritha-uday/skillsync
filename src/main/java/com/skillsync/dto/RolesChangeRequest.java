package com.skillsync.dto;

import java.util.List;

public class RolesChangeRequest {
    private Long actorId; // optional (we derive actorId server-side)
    private List<String> roles;

    public RolesChangeRequest() { } // Jackson
    public RolesChangeRequest(Long actorId, List<String> roles) {
        this.actorId = actorId;
        this.roles = roles;
    }

    public Long getActorId() { return actorId; }
    public void setActorId(Long actorId) { this.actorId = actorId; }
    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }
}
