package com.labsafety.qa.portal.dto;

import java.util.List;

public record PortalHomeCategory(Long id, String name, String code, String icon, String coverUrl,
                                 long docCount, List<PortalDocCard> docs) {
}
