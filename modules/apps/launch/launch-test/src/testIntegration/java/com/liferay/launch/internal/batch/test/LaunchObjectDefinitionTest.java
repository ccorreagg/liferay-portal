/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.batch.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Carlos Correa
 */
@RunWith(Arquillian.class)
public class LaunchObjectDefinitionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-117613")
	public void testObjectDefinitions() throws Exception {
		ObjectDefinition launchSetObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "LaunchSet");

		Assert.assertTrue(launchSetObjectDefinition.isRootNode());
		Assert.assertFalse(
			launchSetObjectDefinition.isSyncRootObjectEntryStatus());

		for (String objectFieldName :
				new String[] {"hasErrors", "isPublishing"}) {

			ObjectField objectField = _objectFieldLocalService.getObjectField(
				launchSetObjectDefinition.getObjectDefinitionId(),
				objectFieldName);

			Assert.assertEquals(
				ObjectFieldConstants.READ_ONLY_TRUE, objectField.getReadOnly());
			Assert.assertTrue(objectField.isIndexed());
		}

		ObjectDefinition launchEntryObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "LaunchEntry");

		Assert.assertFalse(
			launchEntryObjectDefinition.isAllowStandaloneObjectEntry());
		Assert.assertTrue(launchEntryObjectDefinition.isRootDescendantNode());
		Assert.assertEquals(
			launchSetObjectDefinition.getObjectDefinitionId(),
			launchEntryObjectDefinition.getRootObjectDefinitionId());

		ObjectRelationship objectRelationship =
			_objectRelationshipLocalService.getObjectRelationship(
				launchSetObjectDefinition.getObjectDefinitionId(),
				"launchSetToLaunchEntries");

		Assert.assertEquals(
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			objectRelationship.getDeletionType());
		Assert.assertTrue(objectRelationship.isEdge());

		ObjectEntry launchSetObjectEntry = _addObjectEntry(
			launchSetObjectDefinition,
			HashMapBuilder.<String, Serializable>put(
				"name", RandomTestUtil.randomString()
			).build());

		Map<String, Serializable> values = launchSetObjectEntry.getValues();

		Assert.assertFalse(MapUtil.getBoolean(values, "hasErrors"));
		Assert.assertFalse(MapUtil.getBoolean(values, "isPublishing"));

		ObjectEntry launchEntryObjectEntry = _addObjectEntry(
			launchEntryObjectDefinition,
			HashMapBuilder.<String, Serializable>put(
				"baseVersionKey", RandomTestUtil.randomString()
			).put(
				"className", RandomTestUtil.randomString()
			).put(
				"classPK", RandomTestUtil.randomInt()
			).put(
				"r_launchSetToLaunchEntries_c_launchSetId",
				launchSetObjectEntry.getObjectEntryId()
			).build());

		Assert.assertEquals(
			launchSetObjectEntry.getObjectEntryId(),
			launchEntryObjectEntry.getRootObjectEntryId());

		_objectEntryLocalService.deleteObjectEntry(
			launchSetObjectEntry.getObjectEntryId());

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				launchEntryObjectEntry.getObjectEntryId()));
	}

	private ObjectEntry _addObjectEntry(
			ObjectDefinition objectDefinition, Map<String, Serializable> values)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), TestPropsValues.getUserId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		return _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0,
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()), values,
			serviceContext);
	}

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

}