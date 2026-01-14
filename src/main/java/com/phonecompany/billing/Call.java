package com.phonecompany.billing;

import java.time.LocalDateTime;

public record Call(String number, LocalDateTime start, LocalDateTime end) {

}

