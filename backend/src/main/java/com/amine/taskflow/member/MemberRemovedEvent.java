package com.amine.taskflow.member;

/** Published when someone leaves or is removed from a workspace. */
public record MemberRemovedEvent(Long workspaceId, Long userId) {
}
