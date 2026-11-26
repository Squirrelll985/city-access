package com.labsafety.qa.portal.dto;

import java.util.List;

public record PortalHome(List<PortalHomeCategory> categories, long documentCount, long questionCount) {
}
