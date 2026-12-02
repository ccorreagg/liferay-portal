/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.util;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionTable;
import com.liferay.object.petra.sql.dsl.DynamicObjectDefinitionTableUtil;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.object.service.ObjectFieldLocalServiceUtil;
import com.liferay.petra.sql.dsl.Column;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.portal.kernel.exception.PortalException;

import java.util.List;

/**
 * @author Carlos Correa
 */
public class LaunchUtil {

	public static Predicate getEqualsPredicate(
		String fieldName, long objectDefinitionId, Object value) {

		Column<?, Object> column =
			(Column<?, Object>)ObjectFieldLocalServiceUtil.getColumn(
				objectDefinitionId, fieldName);

		return column.eq(value);
	}

	public static List<Long> getLaunchEntryIds(
			ObjectDefinition objectDefinition, Predicate predicate)
		throws PortalException {

		DynamicObjectDefinitionTable dynamicObjectDefinitionTable =
			DynamicObjectDefinitionTableUtil.getDynamicObjectDefinitionTable(
				false, objectDefinition,
				ObjectFieldLocalServiceUtil.getService());

		return ObjectEntryLocalServiceUtil.dslQuery(
			DSLQueryFactoryUtil.select(
				dynamicObjectDefinitionTable.getPrimaryKeyColumn()
			).from(
				dynamicObjectDefinitionTable
			).where(
				predicate
			));
	}

}