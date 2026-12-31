/*
 * Copyright 2025 the original author or authors.
 *
 * All rights reserved. This program and the accompanying materials are
 * made available under the terms of the Eclipse Public License v2.0 which
 * accompanies this distribution and is available at
 *
 * http://www.eclipse.org/legal/epl-v20.html
 */

package org.junitpioneer.jupiter.random;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

public class RandomDemo {

	//tag::employee_service_test_with_utils[]
	@Test
	void employeeServiceTest() {
		var employee = DataUtils.createNewEmployee();
		// ... test code using employee
	}
	//end::employee_service_test_with_utils[]

	//tag::random_basic_use[]
	@Test
	void basicRandomTest(@Random Employee employee) {
		// ... test code using employee
	}
	//end::random_basic_use[]

	//tag::random_with_setter[]
	@Test
	void isCloseToRetirementTest(@Random Employee employee) {
		employee.setAge(65);
		// ... testing isCloseToRetirement() using employee
	}
	//end::random_with_setter[]

	@Nested
	//tag::random_with_seed[]
	@Random.Seed(8123)
	class EmployeeServiceTests {

		@Test
		void raiseTest(@Random Employee employee, @Random int amount) {
			// ... the seeds of both parameters are derived from 8123
		}

		@Test
		@Random.Seed(42)
		void promoteTest(@Random Employee employee) {
			// ... the seed of the parameter is derived from 42
		}

		@Test
		void retireTest(@Random(seed = 11) Employee employee) {
			// ... the seed of the parameter is exactly 11
		}

	}
	//end::random_with_seed[]

	static class DataUtils {

		static Employee createNewEmployee() {
			var employee = new Employee();
			employee.setFirstName("John");
			employee.setLastName("Doe");
			employee.setAge(22);
			employee.setGender(Gender.MALE);
			employee.setDivision("FINANCE");
			employee.setCity("Foo");
			employee.setCountry("Bar");
			return employee;
		}

	}

}
