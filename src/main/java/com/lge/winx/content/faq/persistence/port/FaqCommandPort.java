package com.lge.winx.content.faq.persistence.port;

import com.lge.winx.content.faq.persistence.entity.Faq;

public interface FaqCommandPort {

    Faq save(Faq faq);

    void delete(Faq faq);
}
