/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.internal.set.util;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.transaction.Propagation;
import com.liferay.portal.kernel.transaction.TransactionConfig;
import com.liferay.portal.kernel.transaction.TransactionInvokerUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.io.Serializable;

import java.util.Map;
import java.util.Objects;

/**
 * @author Carlos Correa
 */
public class LaunchSetUtil {

	public static ObjectEntry fetchLaunchSetObjectEntry(long launchSetId) {
		ObjectEntry objectEntry = ObjectEntryLocalServiceUtil.fetchObjectEntry(
			launchSetId);

		if (objectEntry == null) {
			return null;
		}

		if (!_isLaunchSet(objectEntry)) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"Object entry " + launchSetId + " is not a launch set");
			}

			return null;
		}

		return objectEntry;
	}

	public static ObjectEntry getLaunchSetObjectEntry(long launchSetId)
		throws PortalException {

		ObjectEntry objectEntry = ObjectEntryLocalServiceUtil.getObjectEntry(
			launchSetId);

		if (!_isLaunchSet(objectEntry)) {
			throw new PortalException(
				"Object entry " + launchSetId + " is not a launch set");
		}

		return objectEntry;
	}

	public static ObjectEntry updateLaunchSetObjectEntry(
			ObjectEntry launchSetObjectEntry, long userId,
			Map<String, Serializable> values)
		throws PortalException {

		try {
			return TransactionInvokerUtil.invoke(
				_transactionConfig,
				() -> _updateLaunchSetObjectEntry(
					launchSetObjectEntry, userId, values));
		}
		catch (PortalException | RuntimeException exception) {
			throw exception;
		}
		catch (Throwable throwable) {
			throw new PortalException(throwable);
		}
	}

	private static boolean _isLaunchSet(ObjectEntry objectEntry) {
		ObjectDefinition objectDefinition = objectEntry.getObjectDefinition();

		if (objectDefinition == null) {
			return false;
		}

		return Objects.equals(
			objectDefinition.getExternalReferenceCode(), "L_LAUNCH_SET");
	}

	private static ObjectEntry _updateLaunchSetObjectEntry(
			ObjectEntry launchSetObjectEntry, long userId,
			Map<String, Serializable> values)
		throws PortalException {

		if (UserLocalServiceUtil.fetchUser(userId) == null) {
			userId = UserLocalServiceUtil.getGuestUserId(
				launchSetObjectEntry.getCompanyId());
		}

		ServiceContext serviceContext = new ServiceContext();

		serviceContext.setCompanyId(launchSetObjectEntry.getCompanyId());
		serviceContext.setUserId(userId);

		int status = launchSetObjectEntry.getStatus();

		if (status != WorkflowConstants.STATUS_APPROVED) {
			serviceContext.setWorkflowAction(
				WorkflowConstants.ACTION_SAVE_DRAFT);

			if (status != WorkflowConstants.STATUS_DRAFT) {
				ObjectEntryLocalServiceUtil.updateStatus(
					userId, launchSetObjectEntry.getObjectEntryId(),
					WorkflowConstants.STATUS_DRAFT, serviceContext);
			}
		}

		Map<String, Serializable> launchSetValues =
			launchSetObjectEntry.getValues();

		launchSetValues.putAll(values);

		ObjectEntry objectEntry = ObjectEntryLocalServiceUtil.updateObjectEntry(
			userId, launchSetObjectEntry.getObjectEntryId(),
			launchSetObjectEntry.getObjectEntryFolderId(), launchSetValues,
			serviceContext);

		if (objectEntry.getStatus() == status) {
			return objectEntry;
		}

		return ObjectEntryLocalServiceUtil.updateStatus(
			userId, objectEntry.getObjectEntryId(), status, serviceContext);
	}

	private static final Log _log = LogFactoryUtil.getLog(LaunchSetUtil.class);

	private static final TransactionConfig _transactionConfig;

	static {
		TransactionConfig.Builder builder = new TransactionConfig.Builder();

		builder.setPropagation(Propagation.REQUIRED);
		builder.setRollbackForClasses(Exception.class);

		_transactionConfig = builder.build();
	}

}