package com.amine.taskflow.member;

import com.amine.taskflow.member.dto.InvitationResponse;
import com.amine.taskflow.member.dto.MemberResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface MemberMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "username", source = "user.username")
    @Mapping(target = "email", source = "user.email")
    MemberResponse toResponse(WorkspaceMember member);

    InvitationResponse toResponse(Invitation invitation);
}
