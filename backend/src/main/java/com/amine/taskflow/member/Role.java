package com.amine.taskflow.member;

/** Ordered from the least to the most powerful: each role can do everything the previous ones can. */
public enum Role {
    /** Read only. */
    VIEWER,
    /** Cards, comments and checklists. */
    MEMBER,
    /** Boards, lists, labels and invitations. */
    ADMIN,
    /** Everything, including the workspace itself and its members. */
    OWNER;

    public boolean atLeast(Role required) {
        return compareTo(required) >= 0;
    }
}
