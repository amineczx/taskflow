package com.amine.taskflow.workspace;

import com.amine.taskflow.common.exception.ApiException;
import com.amine.taskflow.common.web.PageResponse;
import com.amine.taskflow.common.web.SortWhitelist;
import com.amine.taskflow.member.Role;
import com.amine.taskflow.member.WorkspaceAccess;
import com.amine.taskflow.member.WorkspaceMember;
import com.amine.taskflow.member.WorkspaceMemberRepository;
import com.amine.taskflow.user.User;
import com.amine.taskflow.user.UserRepository;
import com.amine.taskflow.workspace.dto.WorkspaceResponse;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class WorkspaceService {

    private static final SortWhitelist SORT = new SortWhitelist(
            Map.of("name", "workspace.name", "createdAt", "workspace.createdAt"),
            Sort.by("workspace.name"));

    private final WorkspaceRepository workspaces;
    private final WorkspaceMemberRepository members;
    private final UserRepository users;
    private final WorkspaceAccess access;

    public WorkspaceResponse create(Long userId, String name) {
        User user = users.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Ce compte n'existe plus"));
        Workspace workspace = workspaces.save(new Workspace(name.strip()));
        members.save(new WorkspaceMember(workspace, user, Role.OWNER));
        return response(workspace, Role.OWNER, 1);
    }

    @Transactional(readOnly = true)
    public PageResponse<WorkspaceResponse> listMine(Long userId, Pageable pageable) {
        Page<WorkspaceMember> page = members.findByUserId(userId, SORT.apply(pageable));
        Map<Long, Long> counts = members
                .countByWorkspaceIds(page.map(member -> member.getWorkspace().getId()).getContent()).stream()
                .collect(Collectors.toMap(WorkspaceMemberRepository.MemberCount::getWorkspaceId,
                        WorkspaceMemberRepository.MemberCount::getMembers));
        Function<WorkspaceMember, WorkspaceResponse> mapper = member -> response(member.getWorkspace(),
                member.getRole(), counts.get(member.getWorkspace().getId()));
        return PageResponse.of(page, mapper);
    }

    @Transactional(readOnly = true)
    public WorkspaceResponse get(Long workspaceId, Long userId) {
        WorkspaceMember member = access.require(workspaceId, userId, Role.VIEWER);
        return response(member.getWorkspace(), member.getRole(), members.countByWorkspaceId(workspaceId));
    }

    public WorkspaceResponse rename(Long workspaceId, Long userId, String name) {
        WorkspaceMember member = access.require(workspaceId, userId, Role.OWNER);
        member.getWorkspace().setName(name.strip());
        return response(member.getWorkspace(), member.getRole(), members.countByWorkspaceId(workspaceId));
    }

    /** The database cascades to the members, invitations, boards and everything below. */
    public void delete(Long workspaceId, Long userId) {
        WorkspaceMember member = access.require(workspaceId, userId, Role.OWNER);
        workspaces.delete(member.getWorkspace());
    }

    private static WorkspaceResponse response(Workspace workspace, Role role, long memberCount) {
        return new WorkspaceResponse(workspace.getId(), workspace.getName(), role, memberCount,
                workspace.getCreatedAt());
    }
}
