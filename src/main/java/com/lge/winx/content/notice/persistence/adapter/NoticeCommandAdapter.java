package com.lge.winx.content.notice.persistence.adapter;

import com.lge.winx.content.notice.application.dto.NoticeSaveCommand;
import com.lge.winx.content.notice.persistence.entity.Notice;
import com.lge.winx.content.notice.persistence.port.NoticeCommandPort;
import com.lge.winx.content.notice.persistence.repository.NoticeJpaRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NoticeCommandAdapter implements NoticeCommandPort {

    private final NoticeJpaRepository noticeRepository;

    @Override
    public Long save(NoticeSaveCommand command) {
        boolean isCreate = command.getId() == null;
        Notice notice = isCreate
                ? new Notice()
                : noticeRepository.findById(command.getId()).orElseGet(Notice::new);

        if (!isCreate) {
            notice.setId(command.getId());
        }
        notice.setTitle(command.getTitle());
        notice.setContent(command.getContent());
        notice.setStartDate(command.getStartDate());
        notice.setEndDate(command.getEndDate());
        if (command.getIsActive() != null) {
            notice.setIsActive(command.getIsActive());
        }
        if (command.getIsAllRole() != null) {
            notice.setIsAllRole(command.getIsAllRole());
        }
        if (command.getNodeBusinessId() != null) {
            notice.setNodeBusinessId(command.getNodeBusinessId());
        }
        LocalDateTime now = LocalDateTime.now();
        if (isCreate) {
            if (command.getRegId() != null) {
                notice.setRegId(command.getRegId());
            }
            if (notice.getRegDtm() == null) {
                notice.setRegDtm(now);
            }
        } else {
            if (command.getUpdId() != null) {
                notice.setUpdId(command.getUpdId());
            }
            notice.setUpdDtm(command.getUpdDtm() != null ? command.getUpdDtm() : now);
        }

        return noticeRepository.save(notice).getId();
    }

    @Override
    public void deactivate(Long noticeId) {
        noticeRepository.findById(noticeId).ifPresent(notice -> {
            notice.setIsActive(false);
            noticeRepository.save(notice);
        });
    }
}
