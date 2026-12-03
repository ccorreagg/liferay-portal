/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.batch.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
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
	public void testLaunchEntryPermissions() throws Exception {
		ObjectDefinition launchSetObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "LaunchSet");

		ObjectEntry launchSetObjectEntry = _addObjectEntry(
			launchSetObjectDefinition,
			HashMapBuilder.<String, Serializable>put(
				"name", RandomTestUtil.randomString()
			).build());

		ObjectDefinition launchEntryObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "LaunchEntry");

		ObjectEntry launchEntryObjectEntry = _addObjectEntry(
			launchEntryObjectDefinition,
			_getLaunchEntryValues(launchSetObjectEntry));

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		UserTestUtil.setUser(user);

		// Without permissions on the launch set

		Assert.assertThrows(
			PrincipalException.class,
			() -> _objectEntryService.getObjectEntry(
				launchEntryObjectEntry.getObjectEntryId()));
		Assert.assertThrows(
			PrincipalException.class,
			() -> _objectEntryService.addObjectEntry(
				0, launchEntryObjectDefinition.getObjectDefinitionId(), 0,
				LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()),
				_getLaunchEntryValues(launchSetObjectEntry),
				_getServiceContext()));
		Assert.assertThrows(
			PrincipalException.class,
			() -> _objectEntryService.deleteObjectEntry(
				launchEntryObjectEntry.getObjectEntryId()));

		// With the view permission on the launch set

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			launchSetObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(launchSetObjectEntry.getObjectEntryId()),
			role.getRoleId(), new String[] {ActionKeys.VIEW});

		Assert.assertNotNull(
			_objectEntryService.getObjectEntry(
				launchEntryObjectEntry.getObjectEntryId()));

		Assert.assertThrows(
			PrincipalException.class,
			() -> _objectEntryService.addObjectEntry(
				0, launchEntryObjectDefinition.getObjectDefinitionId(), 0,
				LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()),
				_getLaunchEntryValues(launchSetObjectEntry),
				_getServiceContext()));
		Assert.assertThrows(
			PrincipalException.class,
			() -> _objectEntryService.deleteObjectEntry(
				launchEntryObjectEntry.getObjectEntryId()));

		// With the update permission on the launch set

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(),
			launchSetObjectDefinition.getClassName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(launchSetObjectEntry.getObjectEntryId()),
			role.getRoleId(),
			new String[] {ActionKeys.UPDATE, ActionKeys.VIEW});

		Assert.assertNotNull(
			_objectEntryService.addObjectEntry(
				0, launchEntryObjectDefinition.getObjectDefinitionId(), 0,
				LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()),
				_getLaunchEntryValues(launchSetObjectEntry),
				_getServiceContext()));

		_objectEntryService.deleteObjectEntry(
			launchEntryObjectEntry.getObjectEntryId());

		Assert.assertNull(
			_objectEntryLocalService.fetchObjectEntry(
				launchEntryObjectEntry.getObjectEntryId()));
	}

	@Test
	@TestInfo("LPD-117613")
	public void testObjectDefinitions() throws Exception {
		ObjectDefinition launchSetObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "LaunchSet");

		Assert.assertTrue(launchSetObjectDefinition.isRootNode());
		Assert.assertFalse(
			launchSetObjectDefinition.isSyncRootObjectEntryStatus());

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

		ObjectEntry launchEntryObjectEntry = _addObjectEntry(
			launchEntryObjectDefinition,
			_getLaunchEntryValues(launchSetObjectEntry));

		Map<String, Serializable> values = launchEntryObjectEntry.getValues();

		Assert.assertEquals(
			StringBundler.concat(
				values.get("className"), StringPool.POUND,
				values.get("classPK")),
			values.get("assetKey"));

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

		return _objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(), 0,
			LocaleUtil.toLanguageId(LocaleUtil.getSiteDefault()), values,
			_getServiceContext());
	}

	private Map<String, Serializable> _getLaunchEntryValues(
		ObjectEntry launchSetObjectEntry) {

		return HashMapBuilder.<String, Serializable>put(
			"baseVersionKey", RandomTestUtil.randomString()
		).put(
			"className", RandomTestUtil.randomString()
		).put(
			"classPK", RandomTestUtil.randomInt()
		).put(
			"r_launchSetToLaunchEntries_l_launchSetId",
			launchSetObjectEntry.getObjectEntryId()
		).build();
	}

	private ServiceContext _getServiceContext() throws Exception {
		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId(), TestPropsValues.getUserId());

		serviceContext.setWorkflowAction(WorkflowConstants.ACTION_SAVE_DRAFT);

		return serviceContext;
	}

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectEntryService _objectEntryService;

	@Inject
	private ObjectRelationshipLocalService _objectRelationshipLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private UserLocalService _userLocalService;

}