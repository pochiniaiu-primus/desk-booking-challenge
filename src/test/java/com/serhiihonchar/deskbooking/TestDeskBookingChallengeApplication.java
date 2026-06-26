package com.serhiihonchar.deskbooking;

import org.springframework.boot.SpringApplication;

public class TestDeskBookingChallengeApplication {

	public static void main(String[] args) {
		SpringApplication.from(DeskBookingChallengeApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
