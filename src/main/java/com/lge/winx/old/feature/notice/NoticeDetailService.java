package com.lge.winx.old.feature.notice;

import com.lge.winx.old.domain.board.Notice;
import com.lge.winx.old.feature.notice.repository.NoticeRepository;
import com.lge.winx.old.feature.notice.dto.NoticeDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class NoticeDetailService {

    private final NoticeRepository noticeRepository;

    public NoticeDto getNotice(Long id) {
        Notice notice = noticeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notice not found: " + id));
        return convertToDto(notice);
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
