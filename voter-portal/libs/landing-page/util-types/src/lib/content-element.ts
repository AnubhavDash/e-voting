/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {TranslatableText} from "e-voting-libraries-ui-kit";

export type ContentElement =
	| { heading: HeadingContentElement }
	| { paragraph: ParagraphContentElement }
	| { alert: AlertContentElement }
	| { container: ContainerContentElement };

export interface HeadingContentElement {
	level: 1 | 2 | 3 | 4 | 5 | 6;
	text: TranslatableText;
}

export interface ParagraphContentElement {
	text: TranslatableText;
}

export interface AlertContentElement {
	level: "info" | "warning" | "error" | "success";
	contentElements: ContentElement[];
}

export interface ContainerContentElement {
	contentElements: ContentElement[];
}

export function isHeadingContentElement(contentElement: ContentElement): contentElement is { heading: HeadingContentElement } {
	return 'heading' in contentElement;
}

export function isParagraphContentElement(contentElement: ContentElement): contentElement is { paragraph: ParagraphContentElement } {
	return 'paragraph' in contentElement;
}

export function isAlertContentElement(contentElement: ContentElement): contentElement is { alert: AlertContentElement } {
	return 'alert' in contentElement;
}

export function isContainerContentElement(contentElement: ContentElement): contentElement is { container: ContainerContentElement } {
	return 'container' in contentElement;
}

export function isContentElement(layoutElement: any): layoutElement is ContentElement {
	return (
		isHeadingContentElement(layoutElement) ||
		isParagraphContentElement(layoutElement) ||
		isAlertContentElement(layoutElement) ||
		isContainerContentElement(layoutElement)
	);
}