package com.lge.winx.old.feature.notice;

import com.lge.winx.old.domain.board.Notice;
import com.lge.winx.old.feature.notice.repository.NoticeRepository;
import com.lge.winx.old.feature.notice.dto.NoticeDto;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class NoticeListService {

    private final NoticeRepository noticeRepository;

    public Page<NoticeDto> getAllNotices(Pageable pageable) {
        Page<Notice> notices = noticeRepository.findAllByOrderByRegisteredDateDesc(pageable);
        return notices.map(this::convertToDto);
    }

    public List<NoticeDto> getAllNotices() {
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE, Sort.by("registeredDate").descending());
        return getAllNotices(pageable).getContent();
    }

    public Page<NoticeDto> getVisibleNotices(Pageable pageable) {
        Page<Notice> notices = noticeRepository.findByIsVisibleTrueOrderByRegisteredDateDesc(pageable);
        return notices.map(this::convertToDto);
    }

    public List<NoticeDto> getVisibleNotices() {
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE, Sort.by("registeredDate").descending());
        return getVisibleNotices(pageable).getContent();
    }

    public Page<NoticeDto> getActiveVisibleNotices(Pageable pageable, Integer userPermissionCode) {
        LocalDate currentDate = LocalDate.now();
        Page<Notice> notices = noticeRepository.findActiveVisibleNoticesByPermission(currentDate, userPermissionCode,
                pageable);
        return notices.map(this::convertToDto);
    }

    public Page<NoticeDto> getActiveVisibleNotices(Pageable pageable) {
        LocalDate currentDate = LocalDate.now();
        Page<Notice> notices = noticeRepository.findActiveVisibleNotices(currentDate, pageable);
        return notices.map(this::convertToDto);
    }

    public List<NoticeDto> getActiveVisibleNotices() {
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE, Sort.by("registeredDate").descending());
        return getActiveVisibleNotices(pageable).getContent();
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
