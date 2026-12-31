/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.owner;

/**
 * The single place where controllers load an owner that must exist.
 * <p>
 * It is a static helper, not a default method on {@link OwnerRepository}, because the
 * controller tests mock that repository and a mocked default method returns null.
 */
final class OwnerLookup {

	private OwnerLookup() {
	}

	static Owner findRequired(OwnerRepository owners, int ownerId) {
		return owners.findById(ownerId)
			.orElseThrow(() -> new RecordNotFoundException("Owner not found with id: " + ownerId));
	}

}
