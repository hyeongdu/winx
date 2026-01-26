package com.lge.winx.old.feature.notice;

import com.lge.winx.old.domain.board.Notice;
import com.lge.winx.old.domain.common.CommonUserPermission;
import com.lge.winx.old.domain.user.User;
import com.lge.winx.old.feature.notice.repository.NoticeRepository;
import com.lge.winx.old.feature.notice.dto.CreateNoticeRequest;
import com.lge.winx.old.feature.notice.dto.NoticeDto;
import com.lge.winx.old.feature.user.UserRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonUserPermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class NoticeFormService {

    private final NoticeRepository noticeRepository;

    private final UserRepository userRepository;

    private final CommonUserPermissionRepository commonUserPermissionRepository;

    public NoticeDto createNotice(CreateNoticeRequest request, String authorId) {
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new RuntimeException("User not found: " + authorId));

        Notice notice = new Notice();
        notice.setTitle(request.getTitle());
        notice.setContent(request.getContent());
        notice.setStartDate(request.getStartDate());
        notice.setEndDate(request.getEndDate());
        notice.setIsVisible(request.getIsVisible() != null ? request.getIsVisible() : true);
        notice.setAuthor(author);

        if (request.getViewTo() != null) {
            CommonUserPermission viewTo = commonUserPermissionRepository.findById(request.getViewTo())
                    .orElseThrow(() -> new RuntimeException("Permission not found: " + request.getViewTo()));
            notice.setViewTo(viewTo);
        }

        Notice savedNotice = noticeRepository.save(notice);
        return convertToDto(savedNotice);
    }

    public NoticeDto updateNotice(Long id, CreateNoticeRequest request) {
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notice not found: " + id));

        notice.setTitle(request.getTitle());
        notice.setContent(request.getContent());
        notice.setStartDate(request.getStartDate());
        notice.setEndDate(request.getEndDate());
        notice.setIsVisible(request.getIsVisible() != null ? request.getIsVisible() : true);

        if (request.getViewTo() != null) {
            CommonUserPermission viewTo = commonUserPermissionRepository.findById(request.getViewTo())
                    .orElseThrow(() -> new RuntimeException("Permission not found: " + request.getViewTo()));
            notice.setViewTo(viewTo);
        } else {
            notice.setViewTo(null);
        }

        Notice updatedNotice = noticeRepository.save(notice);
        return convertToDto(updatedNotice);
    }

    public void deleteNotice(Long id) {
        if (!noticeRepository.existsById(id)) {
            throw new RuntimeException("Notice not found: " + id);
        }
        noticeRepository.deleteById(id);
    }

    private NoticeDto convertToDto(Notice notice) {
        NoticeDto dto = new NoticeDto();
        dto.setId(notice.getId());
        dto.setTitle(notice.getTitle());
        dto.setContent(notice.getContent());
        dto.setStartDate(notice.getStartDate());
        dto.setEndDate(notice.getEndDate());
        dto.setIsVisible(notice.getIsVisible());
        dto.setRegisteredDate(notice.getRegisteredDate());
        dto.setModifiedDate(notice.getModifiedDate());

        if (notice.getAuthor() != null) {
            dto.setAuthorId(notice.getAuthor().getId());
            dto.setAuthorName(notice.getAuthor().getName());
        }

        if (notice.getViewTo() != null) {
            dto.setViewTo(notice.getViewTo().getPermissionCode());
            dto.setViewToName(notice.getViewTo().getPermissionName());
        }

        return dto;
    }
}
