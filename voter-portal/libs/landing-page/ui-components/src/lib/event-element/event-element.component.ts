/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {Component, Input} from '@angular/core';
import {EventElementPitComponent} from "../event-element-pit/event-element-pit.component";
import {EventElement, isPitEventElement} from "@vp/landing-page-utils-types";

@Component({
	selector: 'vp-event-element',
	standalone: true,
	imports: [
		EventElementPitComponent
	],
	templateUrl: './event-element.component.html'
})
export class EventElementComponent {
	@Input({ required: true }) eventElement!: EventElement;
	protected readonly isPitEventElement = isPitEventElement;
}