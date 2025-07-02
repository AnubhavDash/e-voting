/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {TranslatableText} from "e-voting-libraries-ui-kit";
import {ContentElement} from "./content-element";

export type EventElement =
	| { event: PitEventElement }

export interface PitEventElement extends EventElementBase{
	text: TranslatableText;
	contentElements: ContentElement[];
}

interface EventElementBase {
	type: "PIT" | "DEMO";
	id: string;
}

export function isPitEventElement(eventElement: EventElement): eventElement is { event: PitEventElement } {
	return eventElement.event.type === "PIT";
}

export function isEventElement(layoutElement: any): layoutElement is EventElement {
	return 'event' in layoutElement;
}