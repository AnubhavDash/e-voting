/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
export type FooterCancelMode = CancelMode | false;

export enum CancelMode {
	CancelVote = 'CancelVote',
	LeaveProcess = 'LeaveProcess',
}
