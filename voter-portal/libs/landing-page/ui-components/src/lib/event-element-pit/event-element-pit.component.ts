/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
import {Component, Input} from '@angular/core';
import {EventElement} from "@vp/landing-page-utils-types";
import {ContentElementComponent, ContentElementContainerComponent, ContentElementParagraphComponent} from "@vp/landing-page-ui-components";

@Component({
	selector: 'vp-event-element-pit',
	standalone: true,
	imports: [
		ContentElementContainerComponent,
		ContentElementComponent,
		ContentElementParagraphComponent
	],
	templateUrl: './event-element-pit.component.html'
})
export class EventElementPitComponent {
	@Input({ required: true }) eventElement!: EventElement;
}