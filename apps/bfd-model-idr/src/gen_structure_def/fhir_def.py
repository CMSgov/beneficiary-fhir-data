import json
from pathlib import Path
from typing import Any


# This class was generated with the help of chat.cms.gov
class FHIRDefinitions:
    """Load StructureDefinitions from official FHIR bundles."""

    def __init__(self) -> None:
        self.by_id: dict[str, dict[str, Any]] = {}
        self.__load()

    def __load(self) -> None:
        script_dir: Path = Path(__file__).resolve().parent
        for path in ["R4-def/profiles-resources.json", "R4-def/profiles-types.json"]:
            full_path: Path = script_dir / path
            with full_path.open(encoding="utf-8") as f:
                bundle = json.load(fp=f)
            for entry in bundle.get("entry", []):
                sd = entry.get("resource", {})
                if sd.get("resourceType") == "StructureDefinition":
                    self.by_id.setdefault(sd["id"], sd)

    def __is_primitive_type(self, type_code: str) -> bool:
        """Determine if a FHIR primative type."""
        return type_code[:1].islower()

    def __elements_for(self, type_name: str) -> list[dict[str, str]] | None:
        sd: dict[str, Any] | None = self.by_id.get(type_name)
        if not sd:
            return None
        snap: Any | None = sd.get("snapshot") or sd.get("differential")
        return snap["element"] if snap else []

    def __build_children_index(
        self, elements: list[dict[str, Any]]
    ) -> dict[str, list[dict[str, str]]]:
        """Map a definition path to its direct children, preserving the snapshot's base order."""
        index: dict[str, list[dict[str, Any]]] = {}
        for el in elements:
            path = el["path"]
            if "." in path:
                parent = path.rsplit(".", 1)[0]
                index.setdefault(parent, []).append(el)
        return index

    def __expand_children(
        self,
        children_index: dict[str, list[dict[str, Any]]],
        def_path: str,
        cur_path: str,
        type_chain: set[str],
        depth: int,
        max_depth: int,
        out: list[str],
    ) -> None:
        if depth > max_depth:
            return
        for child in children_index.get(def_path, []):
            self.__expand_child(
                children_index=children_index,
                child=child,
                cur_path=cur_path,
                type_chain=type_chain,
                depth=depth,
                max_depth=max_depth,
                out=out,
            )

    def __expand_child(
        self,
        children_index: dict[str, list[dict[str, Any]]],
        child: dict[str, Any],
        cur_path: str,
        type_chain: set[str],
        depth: int,
        max_depth: int,
        out: list[str],
    ) -> None:
        segment = child["path"].rsplit(".", 1)[-1]
        child_cur_path = f"{cur_path}.{segment}"

        # Recursive backbone elements (e.g. Questionnaire.item) reuse an
        # earlier element's subtree instead of declaring a "type".
        if "contentReference" in child:
            ref = child["contentReference"].lstrip("#")
            out.append(child_cur_path)
            if ref not in type_chain:
                self.__expand_children(
                    children_index=children_index,
                    def_path=ref,
                    cur_path=child_cur_path,
                    type_chain=type_chain | {ref},
                    depth=depth + 1,
                    max_depth=max_depth,
                    out=out,
                )
            return

        types = child.get("type", [])
        if not types:
            # Inline backbone element with no "type" entry at all -
            # children live in the same snapshot.
            out.append(child_cur_path)
            self.__expand_children(
                children_index=children_index,
                def_path=child["path"],
                cur_path=child_cur_path,
                type_chain=type_chain,
                depth=depth + 1,
                max_depth=max_depth,
                out=out,
            )
            return

        is_choice = child_cur_path.endswith("[x]")
        out.append(child_cur_path)  # the element itself, e.g. "diagnosis[x]" or "role"

        for type in types:
            self.__expand_child_type(
                children_index=children_index,
                child=child,
                type=type,
                child_cur_path=child_cur_path,
                is_choice=is_choice,
                type_chain=type_chain,
                depth=depth,
                max_depth=max_depth,
                out=out,
            )

    def __expand_child_type(
        self,
        children_index: dict[str, list[dict[str, Any]]],
        child: dict[str, Any],
        type: dict[str, Any],
        child_cur_path: str,
        is_choice: bool,
        type_chain: set[str],
        depth: int,
        max_depth: int,
        out: list[str],
    ) -> None:
        code = type.get("code", "")

        if is_choice:
            # polymorphic element, e.g. diagnosis[x] -> diagnosisCodeableConcept.
            # Descendants still live under the generic "[x]" path,
            # e.g. diagnosis[x].coding, since that's the addressable
            # path regardless of which concrete type is populated.
            concrete_name = code[0].upper() + code[1:]
            concrete_path = child_cur_path[:-3] + concrete_name
            out.append(concrete_path)

        if code in ("BackboneElement", "Element"):
            # Inline structure - its children are declared in this
            # same snapshot, under child["path"], not in a separate
            # type definition.
            self.__expand_children(
                children_index, child["path"], child_cur_path, type_chain, depth + 1, max_depth, out
            )
            return

        if self.__is_primitive_type(type_code=code) or code in type_chain:
            return  # leaf, or already expanding this type (avoids
            # infinite loops e.g. Extension.extension)

        sub_elements: list[dict[str, str]] | None = self.__elements_for(type_name=code)
        if not sub_elements:
            return  # unresolved type (external profile, etc.)

        sub_children: dict[str, list[dict[str, str]]] = self.__build_children_index(
            elements=sub_elements
        )
        sub_root: str = sub_elements[0]["path"]
        self.__expand_children(
            children_index=sub_children,
            def_path=sub_root,
            cur_path=child_cur_path,
            type_chain=type_chain | {code},
            depth=depth + 1,
            max_depth=max_depth,
            out=out,
        )

    def expand_type_paths(self, resource_type: str, max_depth: int = 8) -> list[str]:
        """List resource_type paths in definition order, expanding referenced types in place."""
        elements: list[dict[str, str]] | None = self.__elements_for(type_name=resource_type)
        if elements is None:
            raise ValueError(f"No StructureDefinition found for {resource_type!r}")

        children_index: dict[str, list[dict[str, str]]] = self.__build_children_index(elements)
        root_path: str = elements[0]["path"]
        out: list[str] = [root_path]
        self.__expand_children(
            children_index=children_index,
            def_path=root_path,
            cur_path=root_path,
            type_chain=set[str]({resource_type}),
            depth=0,
            max_depth=max_depth,
            out=out,
        )
        # Multiple choice-type branches (e.g. CodeableConcept and Reference
        # under diagnosis[x]) can each emit shared base paths like
        # diagnosis[x].id / diagnosis[x].extension. Dedupe while preserving
        # the order paths were first produced in.
        return list[str](dict.fromkeys(out))
